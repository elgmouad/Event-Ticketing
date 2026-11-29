package com.eventticketing.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventticketing.booking.service.EventDirectory.EventData;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import({PostgresTestConfiguration.class, TestTokensConfiguration.class, EventDirectoryTestConfiguration.class})
class BookingLifecycleApiTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private TestTokensConfiguration.TestTokens tokens;

    @Autowired
    private EventDirectoryTestConfiguration.StubEventDirectory directory;

    private ApiClient api;

    @BeforeEach
    void client() {
        api = new ApiClient(port);
        directory.setUnreachable(false);
    }

    @Test
    void aFreeBookingIsConfirmedAtCheckout() {
        EventData event = directory.publish(5, "0.00");
        String token = customer();
        String id = hold(token, event, 2);
        String key = key();

        HttpResponse<String> response = checkout(token, id, key);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"status\":\"CONFIRMED\"");
        assertThat(checkout(token, id, key).body()).isEqualTo(response.body());
        assertThat(checkout(token, id, key()).statusCode()).isEqualTo(409);
        assertThat(available(event)).isEqualTo(3);
        // A confirmed booking is not an active hold: the customer can book again.
        hold(token, event, 1);
    }

    @Test
    void aPaidBookingCannotBeConfirmedBeforePaymentExists() {
        EventData event = directory.publish(5, "5.00");
        String token = customer();
        String id = hold(token, event, 1);

        HttpResponse<String> response = checkout(token, id, key());

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("payment-not-available");
        assertThat(api.get("/api/v1/bookings/" + id, token).body()).contains("\"status\":\"HELD\"");
    }

    @Test
    void checkoutNeedsAnIdempotencyKeyThatWasNotUsedForSomethingElse() {
        EventData event = directory.publish(5, "0.00");
        String token = customer();
        String holdKey = key();
        String id = ApiClient.text(holdRequest(token, event, 1, holdKey), "id");

        assertThat(checkout(token, id, null).statusCode()).isEqualTo(400);
        assertThat(checkout(token, id, holdKey).body()).contains("idempotency-key-reused");
    }

    @Test
    void cancellingAHoldOrAConfirmedBookingReleasesTheTickets() {
        EventData event = directory.publish(5, "0.00");
        String token = customer();
        String held = hold(token, event, 2);

        assertThat(cancel(token, held).body()).contains("\"status\":\"CANCELLED\"");
        assertThat(available(event)).isEqualTo(5);

        String confirmed = hold(token, event, 3);
        checkout(token, confirmed, key());
        assertThat(cancel(token, confirmed).statusCode()).isEqualTo(200);
        assertThat(cancel(token, confirmed).statusCode()).isEqualTo(409);
        assertThat(available(event)).isEqualTo(5);
    }

    @Test
    void cancellationsSentAtTheSameTimeReleaseTheTicketsOnce() {
        EventData event = directory.publish(10, "0.00");
        // These tickets stay reserved: releasing the other booking twice would free some of them.
        hold(customer(), event, 4);
        String token = customer();
        String id = hold(token, event, 3);

        List<Integer> statuses = IntStream.range(0, 6)
                .mapToObj(i -> CompletableFuture.supplyAsync(() -> cancel(token, id).statusCode()))
                .toList()
                .stream()
                .map(CompletableFuture::join)
                .toList();

        assertThat(statuses).filteredOn(status -> status == 200).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(5);
        assertThat(available(event)).isEqualTo(6);
    }

    @Test
    void cancellationIsRefusedAfterTheEventHasStarted() {
        EventData event = directory.publish(5, "0.00");
        String token = customer();
        String id = hold(token, event, 1);
        checkout(token, id, key());
        // The organizer moved the event: it has started now.
        directory.put(event.id(), event.ticketCategories().getFirst().id(), 5, "0.00",
                Instant.now().minusSeconds(60));

        HttpResponse<String> response = cancel(token, id);

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("event-started");
    }

    @Test
    void aCustomerSeesAndChangesOnlyTheirOwnBookings() {
        EventData event = directory.publish(5, "0.00");
        String owner = customer();
        String other = customer();
        String id = hold(owner, event, 1);
        String path = "/api/v1/bookings/" + id;

        assertThat(api.get("/api/v1/bookings", owner).body()).contains(id);
        assertThat(api.get("/api/v1/bookings", other).body()).isEqualTo("[]");
        assertThat(api.get(path + "/history", other).statusCode()).isEqualTo(404);
        assertThat(checkout(other, id, key()).statusCode()).isEqualTo(404);
        assertThat(cancel(other, id).statusCode()).isEqualTo(404);
        assertThat(api.get(path, owner).body()).contains("\"status\":\"HELD\"");
        assertThat(api.get("/api/v1/bookings", null).statusCode()).isEqualTo(401);
    }

    @Test
    void theHistoryShowsEveryStepInOrder() {
        EventData event = directory.publish(5, "0.00");
        String token = customer();
        String id = hold(token, event, 1);
        checkout(token, id, key());
        cancel(token, id);

        String history = api.get("/api/v1/bookings/" + id + "/history", token).body();

        assertThat(history).containsSubsequence("\"version\":1", "TicketsHeld", "\"version\":2",
                "BookingConfirmed", "\"version\":3", "BookingCancelled");
    }

    private HttpResponse<String> holdRequest(String token, EventData event, int quantity, String key) {
        String body = """
                {"eventId":"%s","categoryId":"%s","quantity":%d}"""
                .formatted(event.id(), event.ticketCategories().getFirst().id(), quantity);
        return api.send("POST", "/api/v1/bookings", token, body, key);
    }

    private String hold(String token, EventData event, int quantity) {
        HttpResponse<String> response = holdRequest(token, event, quantity, key());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return ApiClient.text(response, "id");
    }

    private HttpResponse<String> checkout(String token, String id, String key) {
        return api.send("POST", "/api/v1/bookings/" + id + "/checkout", token, null, key);
    }

    private HttpResponse<String> cancel(String token, String id) {
        return api.send("POST", "/api/v1/bookings/" + id + "/cancellation", token, null, null);
    }

    private int available(EventData event) {
        String body = api.get("/api/v1/availability/events/" + event.id(), null).body();
        return Integer.parseInt(body.replaceFirst(".*\"available\":(\\d+).*", "$1"));
    }

    private String customer() {
        return tokens.of(UUID.randomUUID(), "CUSTOMER");
    }

    private static String key() {
        return UUID.randomUUID().toString();
    }
}
