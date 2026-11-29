package com.eventticketing.gateway;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.cloud.config.enabled=false",
        "eureka.client.enabled=false"
})
class EventDetailsCompositionTests {

    private record Answer(int status, String body) {
    }

    private static final AtomicReference<Answer> EVENT = new AtomicReference<>();
    private static final AtomicReference<Answer> AVAILABILITY = new AtomicReference<>();
    private static final AtomicReference<String> RECEIVED_TOKEN = new AtomicReference<>();
    /** One local server plays both services. */
    private static final HttpServer SERVICES = startServices();

    @Value("${local.server.port}")
    private int port;

    @DynamicPropertySource
    static void instances(DynamicPropertyRegistry registry) {
        String address = "http://localhost:" + SERVICES.getAddress().getPort();
        registry.add("spring.cloud.discovery.client.simple.instances.event-service[0].uri", () -> address);
        registry.add("spring.cloud.discovery.client.simple.instances.booking-service[0].uri", () -> address);
    }

    @AfterAll
    static void stop() {
        SERVICES.stop(0);
    }

    @BeforeEach
    void healthyServices() {
        EVENT.set(new Answer(200, "{\"title\":\"Cloud Day\",\"status\":\"PUBLISHED\"}"));
        AVAILABILITY.set(new Answer(200, "{\"categories\":[{\"categoryId\":\"c\",\"available\":33}]}"));
        RECEIVED_TOKEN.set(null);
    }

    @Test
    void theResponseContainsTheEventAndItsAvailability() throws Exception {
        HttpResponse<String> response = details("Bearer abc");

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("Cloud Day", "\"status\":\"AVAILABLE\"", "\"available\":33");
        assertThat(RECEIVED_TOKEN.get()).isEqualTo("Bearer abc");
    }

    @Test
    void theEventIsShownWhenOnlyTheAvailabilityFails() throws Exception {
        AVAILABILITY.set(new Answer(500, "{}"));

        HttpResponse<String> response = details(null);

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("Cloud Day", "UNKNOWN");
    }

    @Test
    void anUnknownEventStays404() throws Exception {
        EVENT.set(new Answer(404, "{}"));

        assertThat(details(null).statusCode()).isEqualTo(404);
    }

    @Test
    void aFailureOfEventServiceGives503() throws Exception {
        EVENT.set(new Answer(500, "{}"));

        assertThat(details(null).statusCode()).isEqualTo(503);
    }

    private HttpResponse<String> details(String authorization) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/v1/events/" + UUID.randomUUID() + "/details"));
        if (authorization != null) {
            request.header("Authorization", authorization);
        }
        try (HttpClient client = HttpClient.newHttpClient()) {
            return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private static HttpServer startServices() {
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/", exchange -> {
                boolean availability = exchange.getRequestURI().getPath().startsWith("/api/v1/availability/");
                if (!availability) {
                    RECEIVED_TOKEN.set(exchange.getRequestHeaders().getFirst("Authorization"));
                }
                Answer answer = availability ? AVAILABILITY.get() : EVENT.get();
                byte[] body = answer.body().getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(answer.status(), body.length);
                try (OutputStream output = exchange.getResponseBody()) {
                    output.write(body);
                }
            });
            server.start();
            return server;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
