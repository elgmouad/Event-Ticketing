package com.eventticketing.auth.repository;

import com.eventticketing.auth.model.OrganizerRequest;
import com.eventticketing.auth.model.OrganizerRequestStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizerRequestRepository extends JpaRepository<OrganizerRequest, UUID> {

    boolean existsByUserIdAndStatus(UUID userId, OrganizerRequestStatus status);

    /** Oldest first, so that no request waits forever. */
    List<OrganizerRequest> findTop100ByStatusOrderByCreatedAt(OrganizerRequestStatus status);
}
