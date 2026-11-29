package com.eventticketing.event.api;

import com.eventticketing.event.model.EventType;
import com.eventticketing.event.service.EventCatalogueService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class EventCatalogueController {

    private static final int MAX_PAGE_SIZE = 50;

    private final EventCatalogueService catalogue;

    public EventCatalogueController(EventCatalogueService catalogue) {
        this.catalogue = catalogue;
    }

    @GetMapping("/api/v1/events")
    EventPageResponse list(@RequestParam(defaultValue = "") String q,
            @RequestParam(required = false) EventType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || page > 10000 || size < 1 || size > MAX_PAGE_SIZE || q.length() > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Use a page of 0 or more, a size from 1 to 50 and a search of 100 characters at most.");
        }
        return EventPageResponse.from(catalogue.published(q, type, page, size));
    }
}
