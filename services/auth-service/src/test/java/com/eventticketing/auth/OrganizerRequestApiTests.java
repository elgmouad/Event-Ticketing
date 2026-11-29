package com.eventticketing.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "auth.bootstrap.admin-email=admin@demo.test",
        "auth.bootstrap.admin-password=test-only-admin-password"
})
@Import(PostgresTestConfiguration.class)
class OrganizerRequestApiTests {

    private static final String PASSWORD = "a-long-demo-password";
    private static final String REQUESTS = "/api/v1/auth/organizer-requests";
    private static final String REVIEWS = "/api/v1/admin/organizer-requests";
    private static final String JUSTIFICATION = """
            {"justification":"I organize the seminars of the computer science club."}""";

    private final HttpClient http = HttpClient.newHttpClient();

    @Value("${local.server.port}")
    private int port;

    @Test
    void aCustomerCanHaveOnlyOnePendingRequest() throws Exception {
        String token = newCustomerToken();

        HttpResponse<String> first = post(REQUESTS, token, JUSTIFICATION);
        HttpResponse<String> second = post(REQUESTS, token, JUSTIFICATION);

        assertThat(first.statusCode()).isEqualTo(201);
        assertThat(first.body()).contains("\"status\":\"PENDING\"");
        assertThat(second.statusCode()).isEqualTo(409);
    }

    @Test
    void requestsSentAtTheSameTimeCreateOnlyOnePendingRequest() throws Exception {
        String token = newCustomerToken();
        List<CompletableFuture<HttpResponse<String>>> calls = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            calls.add(http.sendAsync(request(REQUESTS, token).POST(
                    HttpRequest.BodyPublishers.ofString(JUSTIFICATION)).build(),
                    HttpResponse.BodyHandlers.ofString()));
        }

        List<Integer> statuses = calls.stream().map(call -> call.join().statusCode()).toList();

        assertThat(statuses).filteredOn(status -> status == 201).hasSize(1);
        assertThat(statuses).filteredOn(status -> status == 409).hasSize(5);
    }

    @Test
    void anEmptyOrTooLongJustificationIsRefused() throws Exception {
        String token = newCustomerToken();

        assertThat(post(REQUESTS, token, "{\"justification\":\"  \"}").statusCode()).isEqualTo(400);
        assertThat(post(REQUESTS, token, "{\"justification\":\"" + "a".repeat(501) + "\"}").statusCode())
                .isEqualTo(400);
    }

    @Test
    void onlyAnAdministratorCanReadAndDecideRequests() throws Exception {
        String customer = newCustomerToken();
        String id = value(post(REQUESTS, customer, JUSTIFICATION), "id");

        assertThat(get(REVIEWS, null).statusCode()).isEqualTo(401);
        assertThat(get(REVIEWS, customer).statusCode()).isEqualTo(403);
        assertThat(decide(id, customer, "APPROVE").statusCode()).isEqualTo(403);
        assertThat(get(REVIEWS, administratorToken()).body()).contains(id);
        assertThat(post(REQUESTS, administratorToken(), JUSTIFICATION).statusCode()).isEqualTo(403);
    }

    @Test
    void approvalAddsTheRoleToTheNextAccessToken() throws Exception {
        String email = newCustomer();
        String before = token(email, PASSWORD);
        String id = value(post(REQUESTS, before, JUSTIFICATION), "id");

        HttpResponse<String> decision = decide(id, administratorToken(), "APPROVE");

        assertThat(decision.statusCode()).isEqualTo(200);
        assertThat(decision.body()).contains("\"status\":\"APPROVED\"");
        String after = token(email, PASSWORD);
        assertThat(claims(before)).doesNotContain("ORGANIZER");
        assertThat(claims(after)).contains("CUSTOMER", "ORGANIZER");
        assertThat(post(REQUESTS, after, JUSTIFICATION).statusCode()).isEqualTo(409);
    }

    @Test
    void aRejectedCustomerKeepsTheirRoleAndCanAskAgain() throws Exception {
        String email = newCustomer();
        String id = value(post(REQUESTS, token(email, PASSWORD), JUSTIFICATION), "id");

        assertThat(decide(id, administratorToken(), "REJECT").statusCode()).isEqualTo(200);

        String after = token(email, PASSWORD);
        assertThat(claims(after)).doesNotContain("ORGANIZER");
        assertThat(post(REQUESTS, after, JUSTIFICATION).statusCode()).isEqualTo(201);
    }

    @Test
    void aProcessedRequestCannotBeProcessedAgain() throws Exception {
        String id = value(post(REQUESTS, newCustomerToken(), JUSTIFICATION), "id");
        String administrator = administratorToken();
        decide(id, administrator, "REJECT");

        assertThat(decide(id, administrator, "APPROVE").statusCode()).isEqualTo(409);
        assertThat(get(REVIEWS + "?status=REJECTED", administrator).body()).contains(id);
        assertThat(get(REVIEWS, administrator).body()).doesNotContain(id);
    }

    @Test
    void invalidDecisionsAreRefused() throws Exception {
        String administrator = administratorToken();
        String id = value(post(REQUESTS, newCustomerToken(), JUSTIFICATION), "id");

        assertThat(decide(id, administrator, "MAYBE").statusCode()).isEqualTo(400);
        assertThat(decide(UUID.randomUUID().toString(), administrator, "APPROVE").statusCode()).isEqualTo(404);
        assertThat(get(REVIEWS + "?status=OTHER", administrator).statusCode()).isEqualTo(400);
    }

    private HttpResponse<String> decide(String id, String token, String decision) throws Exception {
        return post(REVIEWS + "/" + id + "/decision", token, "{\"decision\":\"" + decision + "\"}");
    }

    private String newCustomerToken() throws Exception {
        return token(newCustomer(), PASSWORD);
    }

    private String administratorToken() throws Exception {
        return token("admin@demo.test", "test-only-admin-password");
    }

    private String newCustomer() throws Exception {
        String email = "customer-" + UUID.randomUUID() + "@demo.test";
        post("/api/v1/auth/register", null,
                "{\"name\":\"Sara\",\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD));
        return email;
    }

    private String token(String email, String password) throws Exception {
        return value(post("/api/v1/auth/login", null,
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password)), "accessToken");
    }

    private static String claims(String token) {
        return new String(java.util.Base64.getUrlDecoder().decode(token.split("\\.")[1]),
                java.nio.charset.StandardCharsets.UTF_8);
    }

    private static String value(HttpResponse<String> response, String property) {
        Matcher matcher = Pattern.compile("\"" + property + "\":\"([^\"]+)\"").matcher(response.body());
        assertThat(matcher.find()).as(response.body()).isTrue();
        return matcher.group(1);
    }

    private HttpResponse<String> post(String path, String token, String body)
            throws IOException, InterruptedException {
        return http.send(request(path, token).POST(HttpRequest.BodyPublishers.ofString(body)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> get(String path, String token) throws IOException, InterruptedException {
        return http.send(request(path, token).build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpRequest.Builder request(String path, String token) {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json");
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        return builder;
    }
}
