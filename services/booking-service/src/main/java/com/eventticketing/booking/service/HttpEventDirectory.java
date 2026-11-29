package com.eventticketing.booking.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class HttpEventDirectory implements EventDirectory {

    private final RestClient client;

    public HttpEventDirectory(@Value("${booking.event-service-url}") String baseUrl) {
        // Short time limits: a slow dependency must not keep requests waiting.
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build());
        requests.setReadTimeout(Duration.ofSeconds(2));
        this.client = RestClient.builder().baseUrl(baseUrl).requestFactory(requests).build();
    }

    @Override
    public Optional<EventData> find(UUID eventId) {
        try {
            // No token is sent: only data that the public can see is read, never a draft.
            return Optional.ofNullable(
                    client.get().uri("/api/v1/events/{id}", eventId).retrieve().body(EventData.class));
        } catch (HttpClientErrorException.NotFound exception) {
            return Optional.empty();
        } catch (RestClientException exception) {
            throw new UnavailableException(exception);
        }
    }
}
