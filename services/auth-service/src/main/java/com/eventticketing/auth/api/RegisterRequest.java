package com.eventticketing.auth.api;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @Size(min = 12, max = 72) String password) {

    /** BCrypt reads at most 72 bytes, and one character can take several bytes. */
    @AssertTrue(message = "must not be longer than 72 bytes")
    public boolean isPasswordWithinByteLimit() {
        return password == null || password.getBytes(StandardCharsets.UTF_8).length <= 72;
    }

    /** The default representation of a record would write the password to logs. */
    @Override
    public String toString() {
        return "RegisterRequest[password hidden]";
    }
}
