package com.eventticketing.event.api;

import com.eventticketing.event.model.Event;
import com.eventticketing.event.service.EventManagementService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class EventController {

    private final EventManagementService events;

    public EventController(EventManagementService events) {
        this.events = events;
    }

    @PostMapping("/events")
    ResponseEntity<EventResponse> create(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody EventRequest request) {
        Event event = events.create(userId(token), request.details(), request.categoryDetails());
        return ResponseEntity.created(URI.create("/api/v1/events/" + event.getId()))
                .eTag(entityTag(event))
                .body(EventResponse.from(event));
    }

    @PutMapping("/events/{id}")
    ResponseEntity<EventResponse> update(@PathVariable UUID id, @AuthenticationPrincipal Jwt token,
            @RequestHeader(HttpHeaders.IF_MATCH) String ifMatch, @Valid @RequestBody EventRequest request) {
        return respond(events.update(id, userId(token), version(ifMatch), request.details(),
                request.categoryDetails()));
    }

    @PostMapping("/events/{id}/publication")
    ResponseEntity<EventResponse> publish(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return respond(events.publish(id, userId(token)));
    }

    @GetMapping("/events/{id}")
    ResponseEntity<EventResponse> get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return respond(events.visibleEvent(id, token == null ? null : userId(token)));
    }

    @GetMapping("/organizer/events")
    List<EventResponse> ownEvents(@AuthenticationPrincipal Jwt token) {
        return events.eventsOf(userId(token)).stream().map(EventResponse::from).toList();
    }

    private static ResponseEntity<EventResponse> respond(Event event) {
        return ResponseEntity.ok().eTag(entityTag(event)).body(EventResponse.from(event));
    }

    private static String entityTag(Event event) {
        return "\"" + event.getVersion() + "\"";
    }

    /** A value that is not a version of ours can never match. */
    private static long version(String ifMatch) {
        if (ifMatch.matches("\"\\d{1,18}\"")) {
            return Long.parseLong(ifMatch.substring(1, ifMatch.length() - 1));
        }
        return -1;
    }

    private static UUID userId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
