package com.eventticketing.auth.api;

import jakarta.validation.constraints.NotNull;

public record OrganizerDecision(@NotNull Decision decision) {

    public enum Decision {
        APPROVE,
        REJECT
    }
}
