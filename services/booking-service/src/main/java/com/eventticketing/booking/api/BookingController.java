package com.eventticketing.booking.api;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.service.BookingQueryService;
import com.eventticketing.booking.service.HoldService;
import com.eventticketing.booking.service.InventoryService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1")
public class BookingController {

    private final HoldService holds;
    private final BookingQueryService bookings;
    private final InventoryService inventory;

    public BookingController(HoldService holds, BookingQueryService bookings, InventoryService inventory) {
        this.holds = holds;
        this.bookings = bookings;
        this.inventory = inventory;
    }

    @GetMapping("/availability/events/{eventId}")
    AvailabilityResponse availability(@PathVariable UUID eventId) {
        return AvailabilityResponse.from(eventId, inventory.availability(eventId));
    }

    @PostMapping("/bookings")
    ResponseEntity<BookingResponse> hold(@AuthenticationPrincipal Jwt token,
            @RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody HoldRequest request) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The Idempotency-Key header needs 1 to 100 characters.");
        }
        Booking booking = holds.hold(customerId(token), idempotencyKey, request.eventId(), request.categoryId(),
                request.quantity());
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + booking.id()))
                .body(BookingResponse.from(booking));
    }

    @GetMapping("/bookings/{id}")
    BookingResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return BookingResponse.from(bookings.owned(id, customerId(token)));
    }

    private static UUID customerId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
