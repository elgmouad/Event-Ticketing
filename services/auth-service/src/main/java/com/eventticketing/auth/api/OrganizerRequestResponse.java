package com.eventticketing.auth.api;

import com.eventticketing.auth.model.OrganizerRequestStatus;
import com.eventticketing.auth.service.OrganizerRequestService;
import java.time.Instant;
import java.util.UUID;

public record OrganizerRequestResponse(UUID id, OrganizerRequestStatus status, String applicantName,
        String applicantEmail, String justification, Instant createdAt, Instant decidedAt) {

    static OrganizerRequestResponse from(OrganizerRequestService.Review review) {
        return new OrganizerRequestResponse(review.request().getId(), review.request().getStatus(),
                review.applicant().getName(), review.applicant().getEmail(), review.request().getJustification(),
                review.request().getCreatedAt(), review.request().getDecidedAt());
    }
}
