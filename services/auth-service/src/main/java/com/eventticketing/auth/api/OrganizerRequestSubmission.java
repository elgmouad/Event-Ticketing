package com.eventticketing.auth.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record OrganizerRequestSubmission(@NotBlank @Size(max = 500) String justification) {
}
