package com.eventticketing.auth.api;

import com.eventticketing.auth.model.OrganizerRequestStatus;
import com.eventticketing.auth.service.OrganizerRequestService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class OrganizerRequestController {

    private final OrganizerRequestService requests;

    public OrganizerRequestController(OrganizerRequestService requests) {
        this.requests = requests;
    }

    @PostMapping("/auth/organizer-requests")
    @ResponseStatus(HttpStatus.CREATED)
    OrganizerRequestResponse submit(@AuthenticationPrincipal Jwt token,
            @Valid @RequestBody OrganizerRequestSubmission submission) {
        return OrganizerRequestResponse.from(
                requests.submit(UUID.fromString(token.getSubject()), submission.justification()));
    }

    @GetMapping("/admin/organizer-requests")
    List<OrganizerRequestResponse> list(
            @RequestParam(defaultValue = "PENDING") OrganizerRequestStatus status) {
        return requests.withStatus(status).stream().map(OrganizerRequestResponse::from).toList();
    }

    @PostMapping("/admin/organizer-requests/{id}/decision")
    OrganizerRequestResponse decide(@PathVariable UUID id, @AuthenticationPrincipal Jwt token,
            @Valid @RequestBody OrganizerDecision body) {
        return OrganizerRequestResponse.from(requests.decide(id,
                body.decision() == OrganizerDecision.Decision.APPROVE, UUID.fromString(token.getSubject())));
    }
}
