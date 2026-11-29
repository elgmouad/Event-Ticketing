package com.eventticketing.event;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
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
@Import({PostgresTestConfiguration.class, TestTokensConfiguration.class})
class EventManagementApiTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private TestTokensConfiguration.TestTokens tokens;

    private ApiClient api;
    private String owner;
    private String otherOrganizer;
    private String customer;

    @BeforeEach
    void users() {
        api = new ApiClient(port);
        owner = tokens.of(UUID.randomUUID(), "CUSTOMER", "ORGANIZER");
        otherOrganizer = tokens.of(UUID.randomUUID(), "ORGANIZER");
        customer = tokens.of(UUID.randomUUID(), "CUSTOMER");
    }

    @Test
    void aNewEventIsADraft() {
        HttpResponse<String> response = create(completeEvent());

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"status\":\"DRAFT\"", "\"price\":\"5.00\"");
        assertThat(response.headers().firstValue("Location"))
                .hasValue("/api/v1/events/" + ApiClient.text(response, "id"));
        assertThat(response.headers().firstValue("ETag")).isPresent();
    }

    @Test
    void onlyOrganizersCanCreateEvents() {
        assertThat(api.send("POST", "/api/v1/events", null, completeEvent(), null).statusCode()).isEqualTo(401);
        assertThat(api.send("POST", "/api/v1/events", customer, completeEvent(), null).statusCode()).isEqualTo(403);
        assertThat(api.get("/api/v1/organizer/events", customer).statusCode()).isEqualTo(403);
    }

    @Test
    void invalidDataIsRefused() {
        List<String> invalid = List.of(
                completeEvent().replace("\"Cloud Native Day\"", "\" \""),
                completeEvent().replace("CONFERENCE", "PARTY"),
                completeEvent().replace("\"5.00\"", "\"-1.00\""),
                completeEvent().replace("\"5.00\"", "\"1.001\""),
                completeEvent().replace("\"capacity\":120", "\"capacity\":0"),
                completeEvent().replace("EUR", "XYZ"));

        assertThat(invalid).allSatisfy(body -> assertThat(create(body).statusCode()).isEqualTo(400));
    }

    @Test
    void aDraftIsVisibleToItsOwnerOnly() {
        String path = "/api/v1/events/" + ApiClient.text(create(completeEvent()), "id");

        assertThat(api.get(path, owner).statusCode()).isEqualTo(200);
        assertThat(api.get(path, otherOrganizer).statusCode()).isEqualTo(404);
        assertThat(api.get(path, null).statusCode()).isEqualTo(404);
    }

    @Test
    void onlyTheOwnerCanEditOrPublish() {
        HttpResponse<String> created = create(completeEvent());
        String path = "/api/v1/events/" + ApiClient.text(created, "id");

        assertThat(api.send("PUT", path, otherOrganizer, completeEvent(), entityTag(created)).statusCode())
                .isEqualTo(404);
        assertThat(publish(path, otherOrganizer).statusCode()).isEqualTo(404);
        assertThat(publish(path, owner).statusCode()).isEqualTo(200);
        assertThat(api.get(path, null).body()).contains("\"status\":\"PUBLISHED\"");
    }

    @Test
    void anOutdatedVersionIsRefused() {
        HttpResponse<String> created = create(completeEvent());
        String path = "/api/v1/events/" + ApiClient.text(created, "id");
        String renamed = completeEvent().replace("Cloud Native Day", "Cloud Day");

        HttpResponse<String> first = api.send("PUT", path, owner, renamed, entityTag(created));
        HttpResponse<String> second = api.send("PUT", path, owner, completeEvent(), entityTag(created));

        assertThat(first.statusCode()).isEqualTo(200);
        assertThat(entityTag(first)).isNotEqualTo(entityTag(created));
        assertThat(second.statusCode()).isEqualTo(412);
        assertThat(api.get(path, owner).body()).contains("Cloud Day\"");
    }

    @Test
    void anUpdateWithoutIfMatchIsRefused() {
        String path = "/api/v1/events/" + ApiClient.text(create(completeEvent()), "id");

        assertThat(api.send("PUT", path, owner, completeEvent(), null).statusCode()).isEqualTo(400);
    }

    @Test
    void publicationRequiresCompleteDataAndAFutureDate() {
        String incomplete = """
                {"title":"Draft","type":"OTHER","startsAt":"%s"}""".formatted(inDays(10));
        String past = completeEvent().replace(inDays(30), inDays(-1));

        for (String body : List.of(incomplete, past)) {
            HttpResponse<String> created = create(body);
            assertThat(created.statusCode()).isEqualTo(201);
            String path = "/api/v1/events/" + ApiClient.text(created, "id");
            assertThat(publish(path, owner).statusCode()).isEqualTo(409);
        }
    }

    @Test
    void aPublishedCategoryCanGrowButNotShrinkOrDisappear() {
        HttpResponse<String> created = create(completeEvent());
        String path = "/api/v1/events/" + ApiClient.text(created, "id");
        String categoryId = created.body().replaceFirst(".*\"ticketCategories\":\\[\\{\"id\":\"([^\"]+)\".*", "$1");
        String tag = entityTag(publish(path, owner));
        String sameCategory = completeEvent().replace("{\"name\"", "{\"id\":\"" + categoryId + "\",\"name\"");

        String smaller = sameCategory.replace("\"capacity\":120", "\"capacity\":119");
        String removed = completeEvent().replaceAll("\"ticketCategories\":\\[.*]", "\"ticketCategories\":[]");
        assertThat(api.send("PUT", path, owner, smaller, tag).statusCode()).isEqualTo(409);
        assertThat(api.send("PUT", path, owner, removed, tag).statusCode()).isEqualTo(409);

        HttpResponse<String> larger = api.send("PUT", path, owner,
                sameCategory.replace("\"capacity\":120", "\"capacity\":150"), tag);
        assertThat(larger.statusCode()).isEqualTo(200);
        assertThat(larger.body()).contains(categoryId, "\"capacity\":150");
        // A change of a category alone also creates a new version.
        assertThat(entityTag(larger)).isNotEqualTo(tag);
    }

    private HttpResponse<String> create(String body) {
        return api.send("POST", "/api/v1/events", owner, body, null);
    }

    private HttpResponse<String> publish(String path, String token) {
        return api.send("POST", path + "/publication", token, null, null);
    }

    private static String entityTag(HttpResponse<String> response) {
        return response.headers().firstValue("ETag").orElseThrow();
    }

    private static String inDays(int days) {
        return Instant.now().truncatedTo(ChronoUnit.DAYS).plus(days, ChronoUnit.DAYS).toString();
    }

    private static String completeEvent() {
        return """
                {"title":"Cloud Native Day","description":"Containers and observability.","type":"CONFERENCE",\
                "venue":"Auditorium A","startsAt":"%s",\
                "ticketCategories":[{"name":"Student","price":"5.00","currency":"EUR","capacity":120}]}"""
                .formatted(inDays(30));
    }
}
