package com.eventticketing.event.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** An event and its ticket categories. The rules of its life cycle are enforced here. */
@Entity
@Table(name = "event")
public class Event {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(length = 4000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventType type;

    @Column(length = 200)
    private String venue;

    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EventStatus status;

    /** Detects two edits of the same version. */
    @Version
    private long version;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** Changes with every edit, so that the version also increases when only a category changes. */
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @OrderBy("name asc")
    private List<TicketCategory> categories = new ArrayList<>();

    protected Event() {
        // Required by JPA.
    }

    public static Event draft(UUID ownerId, EventDetails details, List<CategoryDetails> categories, Instant now) {
        Event event = new Event();
        event.ownerId = ownerId;
        event.status = EventStatus.DRAFT;
        event.createdAt = now;
        event.change(details, categories, now);
        return event;
    }

    public void change(EventDetails details, List<CategoryDetails> wanted, Instant now) {
        if (status == EventStatus.CANCELLED) {
            throw new EventRuleViolationException("A cancelled event cannot be changed.");
        }
        title = details.title();
        description = details.description();
        type = details.type();
        venue = details.venue();
        startsAt = details.startsAt();
        changeCategories(wanted);
        updatedAt = now;
        if (status == EventStatus.PUBLISHED) {
            requireComplete();
        }
    }

    public void publish(Instant now) {
        if (status != EventStatus.DRAFT) {
            throw new EventRuleViolationException("Only a draft can be published.");
        }
        requireComplete();
        if (!startsAt.isAfter(now)) {
            throw new EventRuleViolationException("The start date must be in the future.");
        }
        status = EventStatus.PUBLISHED;
        updatedAt = now;
    }

    private void changeCategories(List<CategoryDetails> wanted) {
        Map<UUID, TicketCategory> removed = new HashMap<>();
        categories.forEach(category -> removed.put(category.getId(), category));
        List<TicketCategory> added = new ArrayList<>();
        for (CategoryDetails details : wanted) {
            if (details.id() == null) {
                added.add(new TicketCategory(this, details));
                continue;
            }
            TicketCategory existing = removed.remove(details.id());
            if (existing == null) {
                throw new EventRuleViolationException("A ticket category does not belong to this event.");
            }
            // BR-11: after publication the capacity can only increase.
            if (status == EventStatus.PUBLISHED && details.capacity() < existing.getCapacity()) {
                throw new EventRuleViolationException("The capacity of a published category cannot be reduced.");
            }
            existing.apply(details);
        }
        // BR-11: after publication a category cannot be removed.
        if (status == EventStatus.PUBLISHED && !removed.isEmpty()) {
            throw new EventRuleViolationException("A category of a published event cannot be removed.");
        }
        categories.removeAll(removed.values());
        categories.addAll(added);
    }

    private void requireComplete() {
        if (isBlank(description) || isBlank(venue) || categories.isEmpty()) {
            throw new EventRuleViolationException(
                    "A published event needs a description, a venue and at least one ticket category.");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    public boolean isOwnedBy(UUID userId) {
        return ownerId.equals(userId);
    }

    public UUID getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public EventType getType() {
        return type;
    }

    public String getVenue() {
        return venue;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public EventStatus getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public List<TicketCategory> getCategories() {
        return Collections.unmodifiableList(categories);
    }
}
