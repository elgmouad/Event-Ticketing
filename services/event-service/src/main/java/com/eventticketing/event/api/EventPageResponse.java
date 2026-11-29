package com.eventticketing.event.api;

import com.eventticketing.event.model.Event;
import java.util.List;
import org.springframework.data.domain.Page;

public record EventPageResponse(List<EventResponse> items, int page, int size, long totalItems, int totalPages) {

    static EventPageResponse from(Page<Event> result) {
        return new EventPageResponse(result.getContent().stream().map(EventResponse::from).toList(),
                result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }
}
