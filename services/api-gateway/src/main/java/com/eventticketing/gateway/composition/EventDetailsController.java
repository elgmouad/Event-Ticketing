package com.eventticketing.gateway.composition;

import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClientException;

/** API composition: one response with the data of two services. */
@RestController
class EventDetailsController {

    record EventDetails(Map<String, Object> event, Map<String, Object> availability) {
    }

    private static final Map<String, Object> UNKNOWN_AVAILABILITY =
            Map.of("status", "UNKNOWN", "categories", java.util.List.of());

    private final ServiceCaller services;

    EventDetailsController(ServiceCaller services) {
        this.services = services;
    }

    @GetMapping("/api/v1/events/{id}/details")
    ResponseEntity<?> details(@PathVariable UUID id,
            @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization) {
        Map<String, Object> event;
        try {
            // The token is forwarded, so event-service decides who may see a draft.
            event = services.get("event-service", "/api/v1/events/{id}", id, authorization);
        } catch (HttpClientErrorException exception) {
            return problem(exception.getStatusCode());
        } catch (RestClientException | ServiceCaller.NoInstanceException exception) {
            return problem(HttpStatus.SERVICE_UNAVAILABLE);
        }
        return ResponseEntity.ok(new EventDetails(event, availability(id, event)));
    }

    /** The event stays visible when its availability cannot be obtained. */
    private Map<String, Object> availability(UUID id, Map<String, Object> event) {
        if (!"PUBLISHED".equals(event.get("status"))) {
            return UNKNOWN_AVAILABILITY;
        }
        try {
            Map<String, Object> answer =
                    services.get("booking-service", "/api/v1/availability/events/{id}", id, null);
            return Map.of("status", "AVAILABLE", "categories", answer.get("categories"));
        } catch (RestClientException | ServiceCaller.NoInstanceException exception) {
            return UNKNOWN_AVAILABILITY;
        }
    }

    private static ResponseEntity<ProblemDetail> problem(HttpStatusCode status) {
        return ResponseEntity.status(status)
                .contentType(org.springframework.http.MediaType.APPLICATION_PROBLEM_JSON)
                .body(ProblemDetail.forStatus(status));
    }
}
