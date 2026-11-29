package com.eventticketing.auth.service;

import com.eventticketing.auth.model.OrganizerRequest;
import com.eventticketing.auth.model.OrganizerRequestStatus;
import com.eventticketing.auth.model.Role;
import com.eventticketing.auth.model.UserAccount;
import com.eventticketing.auth.repository.OrganizerRequestRepository;
import com.eventticketing.auth.repository.UserAccountRepository;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrganizerRequestService {

    /** A request together with the account that made it. */
    public record Review(OrganizerRequest request, UserAccount applicant) {
    }

    private final OrganizerRequestRepository requests;
    private final UserAccountRepository accounts;
    private final Clock clock;

    public OrganizerRequestService(OrganizerRequestRepository requests, UserAccountRepository accounts,
            Clock clock) {
        this.requests = requests;
        this.accounts = accounts;
        this.clock = clock;
    }

    @Transactional
    public Review submit(UUID userId, String justification) {
        UserAccount applicant = accounts.findById(userId).orElseThrow(InvalidCredentialsException::new);
        // The roles in the database count: the token of the caller can be a few minutes old.
        if (applicant.getRoles().contains(Role.ORGANIZER)) {
            throw new OrganizerRequestProblem(OrganizerRequestProblem.Kind.ALREADY_ORGANIZER);
        }
        if (requests.existsByUserIdAndStatus(userId, OrganizerRequestStatus.PENDING)) {
            throw new OrganizerRequestProblem(OrganizerRequestProblem.Kind.ALREADY_PENDING);
        }
        try {
            OrganizerRequest saved = requests.saveAndFlush(
                    new OrganizerRequest(userId, justification.strip(), clock.instant()));
            return new Review(saved, applicant);
        } catch (DataIntegrityViolationException exception) {
            // Another request of the same customer was saved at the same moment.
            throw new OrganizerRequestProblem(OrganizerRequestProblem.Kind.ALREADY_PENDING);
        }
    }

    @Transactional(readOnly = true)
    public List<Review> withStatus(OrganizerRequestStatus status) {
        List<OrganizerRequest> found = requests.findTop100ByStatusOrderByCreatedAt(status);
        Map<UUID, UserAccount> applicants =
                accounts.findAllById(found.stream().map(OrganizerRequest::getUserId).toList()).stream()
                        .collect(Collectors.toMap(UserAccount::getId, Function.identity()));
        return found.stream()
                .map(request -> new Review(request, applicants.get(request.getUserId())))
                .toList();
    }

    /** BR-13: the caller is an administrator. The decision and the new role are saved together. */
    @Transactional
    public Review decide(UUID requestId, boolean approve, UUID administratorId) {
        OrganizerRequest request = requests.findById(requestId)
                .orElseThrow(() -> new OrganizerRequestProblem(OrganizerRequestProblem.Kind.NOT_FOUND));
        if (request.getStatus() != OrganizerRequestStatus.PENDING) {
            throw new OrganizerRequestProblem(OrganizerRequestProblem.Kind.ALREADY_PROCESSED);
        }
        request.decide(approve ? OrganizerRequestStatus.APPROVED : OrganizerRequestStatus.REJECTED,
                administratorId, clock.instant());
        UserAccount applicant = accounts.findById(request.getUserId()).orElseThrow();
        if (approve) {
            // The next access token of the applicant contains the new role.
            applicant.grant(Role.ORGANIZER);
        }
        return new Review(request, applicant);
    }
}
