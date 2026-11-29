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
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import({PostgresTestConfiguration.class, TestTokensConfiguration.class})
class EventCatalogueApiTests {

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private TestTokensConfiguration.TestTokens tokens;

    @Autowired
    private JdbcTemplate database;

    private ApiClient api;
    private String organizer;

    @BeforeEach
    void emptyCatalogue() {
        database.update("delete from event");
        api = new ApiClient(port);
        organizer = tokens.of(UUID.randomUUID(), "ORGANIZER");
    }

    @Test
    void onlyPublishedEventsAreListed() {
        publish(create("Published talk", "CONFERENCE", 10));
        create("Hidden draft", "CONFERENCE", 10);

        HttpResponse<String> response = api.get("/api/v1/events", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("Published talk", "\"totalItems\":1")
                .doesNotContain("Hidden draft");
        // The draft stays hidden from its owner too: this list is the public catalogue.
        assertThat(api.get("/api/v1/events", organizer).body()).doesNotContain("Hidden draft");
    }

    @Test
    void theListIsPaginatedInDateOrder() {
        publish(create("Third", "OTHER", 30));
        publish(create("First", "OTHER", 10));
        publish(create("Second", "OTHER", 20));

        String firstPage = api.get("/api/v1/events?size=2", null).body();
        String secondPage = api.get("/api/v1/events?size=2&page=1", null).body();

        assertThat(firstPage).contains("\"totalItems\":3", "\"totalPages\":2").doesNotContain("Third");
        assertThat(firstPage.indexOf("First")).isLessThan(firstPage.indexOf("Second"));
        assertThat(secondPage).contains("Third").doesNotContain("First", "Second");
    }

    @Test
    void theListCanBeSearchedByTextAndType() {
        publish(create("Cloud Night", "CONCERT", 10));
        publish(create("Cloud Day", "CONFERENCE", 11));
        publish(create("Chess Open", "SPORT", 12));

        assertThat(api.get("/api/v1/events?q=CLOUD", null).body())
                .contains("Cloud Night", "Cloud Day").doesNotContain("Chess Open");
        assertThat(api.get("/api/v1/events?q=cloud&type=CONCERT", null).body())
                .contains("Cloud Night").doesNotContain("Cloud Day");
        assertThat(api.get("/api/v1/events?q=nothing", null).body()).contains("\"items\":[]");
    }

    @Test
    void wildcardsInTheSearchAreOrdinaryCharacters() {
        publish(create("Cloud Day", "OTHER", 10));

        assertThat(api.get("/api/v1/events?q=%25", null).body()).contains("\"totalItems\":0");
        assertThat(api.get("/api/v1/events?q=_", null).body()).contains("\"totalItems\":0");
    }

    @Test
    void invalidParametersAreRefused() {
        List<String> queries = List.of("size=0", "size=51", "page=-1", "type=PARTY", "page=first");

        assertThat(queries).allSatisfy(
                query -> assertThat(api.get("/api/v1/events?" + query, null).statusCode()).isEqualTo(400));
    }

    @Test
    void theDraftOfAnotherUserReturns404() {
        String id = create("Secret", "OTHER", 10);

        assertThat(api.get("/api/v1/events/" + id, tokens.of(UUID.randomUUID(), "ORGANIZER")).statusCode())
                .isEqualTo(404);
    }

    private String create(String title, String type, int inDays) {
        String body = """
                {"title":"%s","description":"Text","type":"%s","venue":"Hall","startsAt":"%s",\
                "ticketCategories":[{"name":"Standard","price":"0","currency":"EUR","capacity":10}]}"""
                .formatted(title, type, Instant.now().plus(inDays, ChronoUnit.DAYS));
        HttpResponse<String> response = api.send("POST", "/api/v1/events", organizer, body, null);
        assertThat(response.statusCode()).isEqualTo(201);
        return ApiClient.text(response, "id");
    }

    private void publish(String id) {
        assertThat(api.send("POST", "/api/v1/events/" + id + "/publication", organizer, null, null).statusCode())
                .isEqualTo(200);
    }
}
