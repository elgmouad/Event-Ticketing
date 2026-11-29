package com.eventticketing.auth.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/** A request of a customer to become an organizer. It is decided once. */
@Entity
@Table(name = "organizer_request")
public class OrganizerRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false, length = 500)
    private String justification;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrganizerRequestStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "decided_at")
    private Instant decidedAt;

    @Column(name = "decided_by")
    private UUID decidedBy;

    /** Two administrators deciding at the same time cannot both succeed. */
    @Version
    private long version;

    protected OrganizerRequest() {
        // Required by JPA.
    }

    public OrganizerRequest(UUID userId, String justification, Instant createdAt) {
        this.userId = userId;
        this.justification = justification;
        this.status = OrganizerRequestStatus.PENDING;
        this.createdAt = createdAt;
    }

    public void decide(OrganizerRequestStatus decision, UUID administratorId, Instant now) {
        if (status != OrganizerRequestStatus.PENDING || decision == OrganizerRequestStatus.PENDING) {
            throw new IllegalStateException("A request is decided once, from the state PENDING.");
        }
        status = decision;
        decidedBy = administratorId;
        decidedAt = now;
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public String getJustification() {
        return justification;
    }

    public OrganizerRequestStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }
}
