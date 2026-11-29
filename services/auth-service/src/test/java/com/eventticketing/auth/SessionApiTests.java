package com.eventticketing.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.eventticketing.auth.service.AccessTokenService;
import com.eventticketing.auth.service.SigningKey;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false",
        "auth.bootstrap.admin-email=Admin@demo.test",
        "auth.bootstrap.admin-password=test-only-admin-password",
        "auth.bootstrap.organizer-email=organizer@demo.test",
        "auth.bootstrap.organizer-password=test-only-organizer-password"
})
@Import(PostgresTestConfiguration.class)
class SessionApiTests {

    private static final String PASSWORD = "a-long-demo-password";

    @Value("${local.server.port}")
    private int port;

    @Autowired
    private JdbcTemplate database;

    @Autowired
    private JwtEncoder encoder;

    @Autowired
    private SigningKey signingKey;

    @Test
    void correctCredentialsReturnAnAccessTokenAndAProtectedRefreshCookie() throws Exception {
        String email = newCustomer();

        HttpResponse<String> response = login(email, PASSWORD);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"tokenType\":\"Bearer\"", "\"expiresIn\":900");
        assertThat(setCookie(response, "refresh_token"))
                .contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api/v1/auth");
        assertThat(setCookie(response, "XSRF-TOKEN"))
                .contains("Secure", "SameSite=Strict")
                .doesNotContain("HttpOnly");
    }

    @Test
    void onlyTheHashOfTheRefreshTokenIsStored() throws Exception {
        String refreshToken = cookieValue(login(newCustomer(), PASSWORD), "refresh_token");

        List<String> stored = database.queryForList("select token_hash from refresh_token", String.class);

        assertThat(stored).isNotEmpty().doesNotContain(refreshToken);
    }

    @Test
    void aWrongPasswordAndAnUnknownEmailGiveTheSameAnswer() throws Exception {
        HttpResponse<String> wrongPassword = login(newCustomer(), "not-the-right-password");
        HttpResponse<String> unknownEmail = login("nobody@demo.test", PASSWORD);

        assertThat(wrongPassword.statusCode()).isEqualTo(401);
        assertThat(unknownEmail.statusCode()).isEqualTo(401);
        assertThat(wrongPassword.body()).isEqualTo(unknownEmail.body());
    }

    @Test
    void theAccessTokenGivesAccessToTheOwnAccount() throws Exception {
        String email = newCustomer();

        HttpResponse<String> response = get("/api/v1/auth/me", accessToken(login(email, PASSWORD)));

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(email, "CUSTOMER").doesNotContain("password");
    }

    @Test
    void aProtectedEndpointRefusesAMissingOrAlteredToken() throws Exception {
        String token = accessToken(login(newCustomer(), PASSWORD));
        String altered = token.substring(0, token.length() - 8) + "AAAAAAAA";

        assertThat(get("/api/v1/auth/me", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/v1/auth/me", altered).statusCode()).isEqualTo(401);
    }

    @Test
    void anExpiredTokenOrATokenForAnotherAudienceIsRefused() {
        Instant now = Instant.now();
        String expired = signedToken(now.minusSeconds(3600), now.minusSeconds(600), AccessTokenService.AUDIENCE);
        String otherAudience = signedToken(now, now.plusSeconds(600), "another-application");

        assertThat(List.of(expired, otherAudience)).allSatisfy(
                token -> assertThat(get("/api/v1/auth/me", token).statusCode()).isEqualTo(401));
    }

    @Test
    void administrationEndpointsRequireTheAdministratorRole() throws Exception {
        String customer = accessToken(login(newCustomer(), PASSWORD));
        String administrator = accessToken(login("admin@demo.test", "test-only-admin-password"));

        assertThat(get("/api/v1/admin/unknown", null).statusCode()).isEqualTo(401);
        assertThat(get("/api/v1/admin/unknown", customer).statusCode()).isEqualTo(403);
        // Allowed through security; no such endpoint exists.
        assertThat(get("/api/v1/admin/unknown", administrator).statusCode()).isEqualTo(404);
    }

    @Test
    void theDemonstrationOrganizerIsCreatedFromTheSettings() throws Exception {
        String token = accessToken(login("organizer@demo.test", "test-only-organizer-password"));

        assertThat(get("/api/v1/auth/me", token).body()).contains("CUSTOMER", "ORGANIZER").doesNotContain("ADMIN");
    }

    @Test
    void refreshReplacesTheTokenAndReuseEndsTheSession() throws Exception {
        HttpResponse<String> signedIn = login(newCustomer(), PASSWORD);
        String first = cookieValue(signedIn, "refresh_token");

        HttpResponse<String> refreshed = withCookie("/api/v1/auth/refresh", first, "csrf", "csrf");
        String second = cookieValue(refreshed, "refresh_token");

        assertThat(refreshed.statusCode()).isEqualTo(200);
        assertThat(second).isNotEqualTo(first);
        assertThat(withCookie("/api/v1/auth/refresh", first, "csrf", "csrf").statusCode()).isEqualTo(401);
        assertThat(withCookie("/api/v1/auth/refresh", second, "csrf", "csrf").statusCode()).isEqualTo(401);
    }

    @Test
    void cookieEndpointsRequireAMatchingCsrfToken() throws Exception {
        String refreshToken = cookieValue(login(newCustomer(), PASSWORD), "refresh_token");

        assertThat(withCookie("/api/v1/auth/refresh", refreshToken, "csrf", null).statusCode()).isEqualTo(403);
        assertThat(withCookie("/api/v1/auth/refresh", refreshToken, "csrf", "other").statusCode()).isEqualTo(403);
        assertThat(withCookie("/api/v1/auth/logout", refreshToken, "csrf", "other").statusCode()).isEqualTo(403);
        // The rejected requests changed nothing.
        assertThat(withCookie("/api/v1/auth/refresh", refreshToken, "csrf", "csrf").statusCode()).isEqualTo(200);
    }

    @Test
    void afterSignOutTheRefreshTokenCannotBeUsed() throws Exception {
        String refreshToken = cookieValue(login(newCustomer(), PASSWORD), "refresh_token");

        HttpResponse<String> signedOut = withCookie("/api/v1/auth/logout", refreshToken, "csrf", "csrf");

        assertThat(signedOut.statusCode()).isEqualTo(204);
        assertThat(setCookie(signedOut, "refresh_token")).contains("Max-Age=0");
        assertThat(withCookie("/api/v1/auth/refresh", refreshToken, "csrf", "csrf").statusCode()).isEqualTo(401);
    }

    @Test
    void thePublicKeyEndpointNeverExposesThePrivateKey() {
        HttpResponse<String> response = get("/.well-known/jwks.json", null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body())
                .contains("\"kty\":\"RSA\"", signingKey.key().getKeyID())
                .doesNotContain("\"d\":", "\"p\":", "\"q\":");
    }

    private String signedToken(Instant issuedAt, Instant expiresAt, String audience) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(AccessTokenService.ISSUER)
                .audience(List.of(audience))
                .subject(UUID.randomUUID().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("roles", List.of("CUSTOMER"))
                .build();
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(signingKey.key().getKeyID()).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    private String newCustomer() throws IOException, InterruptedException {
        String email = "user-" + UUID.randomUUID() + "@demo.test";
        String body = """
                {"name":"Demo","email":"%s","password":"%s"}""".formatted(email, PASSWORD);
        assertThat(send(post("/api/v1/auth/register", body)).statusCode()).isEqualTo(201);
        return email;
    }

    private HttpResponse<String> login(String email, String password) {
        return send(post("/api/v1/auth/login", """
                {"email":"%s","password":"%s"}""".formatted(email, password)));
    }

    private HttpResponse<String> withCookie(String path, String refreshToken, String csrfCookie, String csrfHeader) {
        HttpRequest.Builder request = request(path)
                .header("Cookie", "refresh_token=" + refreshToken + "; XSRF-TOKEN=" + csrfCookie)
                .POST(HttpRequest.BodyPublishers.noBody());
        if (csrfHeader != null) {
            request.header("X-XSRF-TOKEN", csrfHeader);
        }
        return send(request);
    }

    private HttpResponse<String> get(String path, String accessToken) {
        HttpRequest.Builder request = request(path);
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return send(request);
    }

    private HttpRequest.Builder post(String path, String body) {
        return request(path)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://localhost:" + port + path));
    }

    private static HttpResponse<String> send(HttpRequest.Builder request) {
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        } catch (IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(exception);
        }
    }

    private static String accessToken(HttpResponse<String> response) {
        Matcher matcher = Pattern.compile("\"accessToken\":\"([^\"]+)\"").matcher(response.body());
        assertThat(matcher.find()).as("access token in the response").isTrue();
        return matcher.group(1);
    }

    private static String setCookie(HttpResponse<String> response, String name) {
        return response.headers().allValues("set-cookie").stream()
                .filter(value -> value.startsWith(name + "="))
                .findFirst()
                .orElseThrow(() -> new AssertionError("No cookie named " + name));
    }

    private static String cookieValue(HttpResponse<String> response, String name) {
        String cookie = setCookie(response, name);
        return cookie.substring(name.length() + 1, cookie.indexOf(';'));
    }
}
