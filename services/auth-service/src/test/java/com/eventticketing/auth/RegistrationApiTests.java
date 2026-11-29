package com.eventticketing.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
@Import(PostgresTestConfiguration.class)
class RegistrationApiTests {

    private static final String PASSWORD = "a-long-demo-password";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcTemplate database;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void emptyDatabase() {
        database.update("delete from user_account");
    }

    @Test
    void validDataCreatesACustomerAccount() throws IOException, InterruptedException {
        HttpResponse<String> response = register(body("Sara Demo", "Sara@Demo.test", PASSWORD));

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.headers().firstValue("Location")).hasValue("/api/v1/auth/me");
        assertThat(response.body())
                .contains("\"email\":\"sara@demo.test\"", "\"roles\":[\"CUSTOMER\"]")
                .doesNotContain(PASSWORD, "passwordHash");
        assertThat(database.queryForList("select role from user_role", String.class)).containsExactly("CUSTOMER");
    }

    @Test
    void thePasswordIsStoredOnlyAsASaltedHash() throws IOException, InterruptedException {
        register(body("First", "first@demo.test", PASSWORD));
        register(body("Second", "second@demo.test", PASSWORD));

        var hashes = database.queryForList("select password_hash from user_account", String.class);

        assertThat(hashes).hasSize(2).doesNotHaveDuplicates().allSatisfy(hash -> {
            assertThat(hash).startsWith("$2").doesNotContain(PASSWORD);
            assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
        });
    }

    @Test
    void anAlreadyRegisteredEmailIsRefused() throws IOException, InterruptedException {
        register(body("Sara", "sara@demo.test", PASSWORD));

        HttpResponse<String> response = register(body("Other", "SARA@demo.test", PASSWORD));

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.headers().firstValue("Content-Type")).hasValueSatisfying(
                type -> assertThat(type).startsWith("application/problem+json"));
        assertThat(response.body()).contains("email-already-registered");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"email\":\"sara@demo.test\",\"password\":\"a-long-demo-password\"}",
            "{\"name\":\" \",\"email\":\"sara@demo.test\",\"password\":\"a-long-demo-password\"}",
            "{\"name\":\"Sara\",\"email\":\"not-an-email\",\"password\":\"a-long-demo-password\"}",
            "{\"name\":\"Sara\",\"email\":\"sara@demo.test\",\"password\":\"too-short\"}",
            "{\"name\":\"Sara\",\"email\":\"sara@demo.test\"}",
            "{not json"
    })
    void invalidDataIsRefused(String body) throws IOException, InterruptedException {
        HttpResponse<String> response = register(body);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(database.queryForObject("select count(*) from user_account", Integer.class)).isZero();
    }

    @Test
    void aPasswordLongerThan72BytesIsRefused() throws IOException, InterruptedException {
        HttpResponse<String> response = register(body("Sara", "sara@demo.test", "é".repeat(37)));

        assertThat(response.statusCode()).isEqualTo(400);
    }

    @Test
    void rolesSentByTheClientAreIgnored() throws IOException, InterruptedException {
        register("{\"name\":\"Sara\",\"email\":\"sara@demo.test\",\"password\":\"" + PASSWORD
                + "\",\"roles\":[\"ADMIN\"]}");

        assertThat(database.queryForList("select role from user_role", String.class)).containsExactly("CUSTOMER");
    }

    private static String body(String name, String email, String password) {
        return """
                {"name":"%s","email":"%s","password":"%s"}""".formatted(name, email, password);
    }

    private HttpResponse<String> register(String body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/register"))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json, application/problem+json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request, HttpResponse.BodyHandlers.ofString());
        }
    }
}
