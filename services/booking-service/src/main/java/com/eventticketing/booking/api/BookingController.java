package com.eventticketing.booking.api;

import com.eventticketing.booking.model.Booking;
import com.eventticketing.booking.model.BookingEvent;
import com.eventticketing.booking.service.BookingCommandService;
import com.eventticketing.booking.service.BookingQueryService;
import com.eventticketing.booking.service.HoldService;
import com.eventticketing.booking.service.InventoryService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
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
    private final BookingCommandService commands;
    private final InventoryService inventory;

    public BookingController(HoldService holds, BookingQueryService bookings, BookingCommandService commands,
            InventoryService inventory) {
        this.holds = holds;
        this.bookings = bookings;
        this.commands = commands;
        this.inventory = inventory;
    }

    @GetMapping("/availability/events/{eventId}")
    AvailabilityResponse availability(@PathVariable UUID eventId) {
        return AvailabilityResponse.from(eventId, inventory.availability(eventId));
    }

    @PostMapping("/bookings")
    ResponseEntity<BookingResponse> hold(@AuthenticationPrincipal Jwt token,
            @RequestHeader("Idempotency-Key") String idempotencyKey, @Valid @RequestBody HoldRequest request) {
        Booking booking = holds.hold(customerId(token), requireValidKey(idempotencyKey), request.eventId(),
                request.categoryId(), request.quantity());
        return ResponseEntity.created(URI.create("/api/v1/bookings/" + booking.id()))
                .body(BookingResponse.from(booking));
    }

    @GetMapping("/bookings")
    List<BookingResponse> list(@AuthenticationPrincipal Jwt token) {
        return bookings.ownedBy(customerId(token)).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/bookings/{id}/history")
    List<HistoryEntry> history(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        List<BookingEvent> events = bookings.history(id, customerId(token));
        return IntStream.range(0, events.size())
                .mapToObj(index -> new HistoryEntry(index + 1, events.get(index).type(),
                        events.get(index).occurredAt()))
                .toList();
    }

    @PostMapping("/bookings/{id}/checkout")
    BookingResponse checkout(@PathVariable UUID id, @AuthenticationPrincipal Jwt token,
            @RequestHeader("Idempotency-Key") String idempotencyKey) {
        return BookingResponse.from(commands.checkout(customerId(token), id, requireValidKey(idempotencyKey)));
    }

    @PostMapping("/bookings/{id}/cancellation")
    BookingResponse cancel(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return BookingResponse.from(commands.cancel(customerId(token), id));
    }

    @GetMapping("/bookings/{id}")
    BookingResponse get(@PathVariable UUID id, @AuthenticationPrincipal Jwt token) {
        return BookingResponse.from(bookings.owned(id, customerId(token)));
    }

    private static String requireValidKey(String idempotencyKey) {
        if (idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "The Idempotency-Key header needs 1 to 100 characters.");
        }
        return idempotencyKey;
    }

    private static UUID customerId(Jwt token) {
        return UUID.fromString(token.getSubject());
    }
}
