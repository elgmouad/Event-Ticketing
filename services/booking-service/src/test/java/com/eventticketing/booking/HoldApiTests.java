package com.eventticketing.booking;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.repository.BookingEventStore;
import com.eventticketing.booking.repository.BookingViewRepository;
import com.eventticketing.booking.service.EventDirectory.EventData;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import({PostgresTestConfiguration.class, TestTokensConfiguration.class, EventDirectoryTestConfiguration.class})
class HoldApiTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private TestTokensConfiguration.TestTokens tokens;

    @Autowired
    private EventDirectoryTestConfiguration.StubEventDirectory directory;

    @Autowired
    private JdbcClient database;

    @Autowired
    private BookingEventStore eventStore;

    @Autowired
    private BookingViewRepository bookingViews;

    private ApiClient api;

    @BeforeEach
    void client() {
        api = new ApiClient(port);
        directory.setUnreachable(false);
    }

    @Test
    void aHoldReservesTicketsForTenMinutes() {
        EventData event = directory.publish(10, "5.00");
        Instant before = Instant.now();

        HttpResponse<String> response = hold(customer(), event, 3, key());

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"status\":\"HELD\"", "\"totalAmount\":\"15.00\"");
        assertThat(response.headers().firstValue("Location"))
                .hasValue("/api/v1/bookings/" + ApiClient.text(response, "id"));
        assertThat(Instant.parse(ApiClient.text(response, "expiresAt")))
                .isBetween(before.plus(10, ChronoUnit.MINUTES).minusSeconds(1),
                        Instant.now().plus(10, ChronoUnit.MINUTES).plusSeconds(1));
        assertThat(available(event)).isEqualTo(7);
    }

    @Test
    void aHoldCoversOneToFourTickets() {
        EventData event = directory.publish(10, "5.00");

        assertThat(hold(customer(), event, 0, key()).statusCode()).isEqualTo(400);
        assertThat(hold(customer(), event, 5, key()).statusCode()).isEqualTo(400);
        assertThat(hold(customer(), event, 4, key()).statusCode()).isEqualTo(201);
    }

    @Test
    void insufficientStockIsRefusedAndChangesNothing() {
        EventData event = directory.publish(2, "0.00");

        HttpResponse<String> response = hold(customer(), event, 3, key());

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("insufficient-stock");
        assertThat(available(event)).isEqualTo(2);
    }

    @Test
    void concurrentRequestsNeverExceedTheCapacity() throws Exception {
        EventData event = directory.publish(10, "1.00");
        available(event);
        List<String> customers = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            customers.add(customer());
        }

        List<Integer> statuses = inParallel(customers.stream()
                .<java.util.concurrent.Callable<Integer>>map(
                        token -> () -> hold(token, event, 1, key()).statusCode())
                .toList());

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(10);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(20);
        assertThat(available(event)).isZero();
    }

    @Test
    void aSecondActiveHoldIsRefusedEvenWhenSentAtTheSameTime() throws Exception {
        EventData event = directory.publish(20, "1.00");
        String token = customer();
        available(event);

        List<Integer> statuses = inParallel(java.util.Collections.nCopies(6,
                () -> hold(token, event, 2, key()).statusCode()));

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(5);
        assertThat(available(event)).isEqualTo(18);
    }

    @Test
    void aRepeatedRequestWithTheSameKeyCreatesNoSecondBooking() throws Exception {
        EventData event = directory.publish(20, "1.00");
        String token = customer();
        String key = key();
        available(event);

        List<String> bodies = inParallel(java.util.Collections.nCopies(5,
                () -> hold(token, event, 2, key).body()));
        HttpResponse<String> later = hold(token, event, 2, key);

        assertThat(later.statusCode()).isEqualTo(201);
        assertThat(bodies).allSatisfy(body -> assertThat(body).isEqualTo(later.body()));
        assertThat(available(event)).isEqualTo(18);
    }

    @Test
    void aKeyCannotBeReusedForAnotherRequest() {
        EventData event = directory.publish(20, "1.00");
        String token = customer();
        String key = key();
        hold(token, event, 1, key);

        HttpResponse<String> response = hold(token, event, 2, key);

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("idempotency-key-reused");
    }

    @Test
    void theHistoryIsRecordedAsEventsAndRebuildsTheReadModel() {
        EventData event = directory.publish(5, "7.50");
        UUID customerId = UUID.randomUUID();

        UUID bookingId = UUID.fromString(
                ApiClient.text(hold(tokens.of(customerId, "CUSTOMER"), event, 2, key()), "id"));

        Booking replayed = Booking.replay(eventStore.history(bookingId));
        assertThat(replayed).usingRecursiveComparison()
                .withComparatorForType(java.math.BigDecimal::compareTo, java.math.BigDecimal.class)
                .isEqualTo(bookingViews.findOwned(bookingId, customerId).orElseThrow());
        assertThat(count("select count(*) from outbox_message where aggregate_id = :id and type = 'TicketsHeld'",
                bookingId)).isEqualTo(1);
    }

    @Test
    void aLaterPriceChangeDoesNotAffectTheBooking() {
        EventData event = directory.publish(5, "7.50");
        String token = customer();
        String id = ApiClient.text(hold(token, event, 2, key()), "id");

        directory.put(event.id(), categoryOf(event), 5, "99.00", event.startsAt());
        available(event);

        assertThat(api.get("/api/v1/bookings/" + id, token).body()).contains("\"totalAmount\":\"15.00\"");
    }

    @Test
    void onlyTheOwnerCanReadABooking() {
        EventData event = directory.publish(5, "1.00");
        String token = customer();
        String path = "/api/v1/bookings/" + ApiClient.text(hold(token, event, 1, key()), "id");

        assertThat(api.get(path, token).statusCode()).isEqualTo(200);
        assertThat(api.get(path, customer()).statusCode()).isEqualTo(404);
        assertThat(api.get(path, null).statusCode()).isEqualTo(401);
    }

    @Test
    void bookingNeedsTheCustomerRoleAndAKey() {
        EventData event = directory.publish(5, "1.00");

        assertThat(hold(null, event, 1, key()).statusCode()).isEqualTo(401);
        assertThat(hold(tokens.of(UUID.randomUUID(), "ADMIN"), event, 1, key()).statusCode()).isEqualTo(403);
        assertThat(hold(customer(), event, 1, null).statusCode()).isEqualTo(400);
    }

    @Test
    void anUnknownOrStartedEventCannotBeBooked() {
        EventData started = directory.put(UUID.randomUUID(), UUID.randomUUID(), 5, "1.00",
                Instant.now().minusSeconds(60));
        EventData unknown = new EventData(UUID.randomUUID(), "PUBLISHED", "x", started.startsAt(),
                started.ticketCategories());

        assertThat(hold(customer(), started, 1, key()).statusCode()).isEqualTo(409);
        assertThat(hold(customer(), unknown, 1, key()).statusCode()).isEqualTo(404);
        assertThat(api.get("/api/v1/availability/events/" + unknown.id(), null).statusCode()).isEqualTo(404);
    }

    @Test
    void aKnownEventCanBeBookedWhileEventServiceIsDown() {
        EventData known = directory.publish(5, "1.00");
        available(known);
        EventData neverSeen = directory.publish(5, "1.00");
        directory.setUnreachable(true);

        assertThat(hold(customer(), known, 1, key()).statusCode()).isEqualTo(201);
        assertThat(available(known)).isEqualTo(4);
        assertThat(hold(customer(), neverSeen, 1, key()).statusCode()).isEqualTo(503);
    }

    private HttpResponse<String> hold(String token, EventData event, int quantity, String key) {
        String body = """
                {"eventId":"%s","categoryId":"%s","quantity":%d}"""
                .formatted(event.id(), categoryOf(event), quantity);
        return api.send("POST", "/api/v1/bookings", token, body, key);
    }

    private int available(EventData event) {
        HttpResponse<String> response = api.get("/api/v1/availability/events/" + event.id(), null);
        assertThat(response.statusCode()).isEqualTo(200);
        return Integer.parseInt(response.body().replaceFirst(".*\"available\":(\\d+).*", "$1"));
    }

    private long count(String sql, UUID id) {
        return database.sql(sql).param("id", id).query(Long.class).single();
    }

    private String customer() {
        return tokens.of(UUID.randomUUID(), "CUSTOMER");
    }

    private static UUID categoryOf(EventData event) {
        return event.ticketCategories().getFirst().id();
    }

    private static String key() {
        return UUID.randomUUID().toString();
    }

    /** Starts all calls at the same moment. */
    private static <T> List<T> inParallel(List<java.util.concurrent.Callable<T>> calls) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newFixedThreadPool(calls.size())) {
            List<Future<T>> futures = calls.stream()
                    .map(call -> executor.submit(() -> {
                        start.await();
                        return call.call();
                    }))
                    .toList();
            start.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        }
    }
}
