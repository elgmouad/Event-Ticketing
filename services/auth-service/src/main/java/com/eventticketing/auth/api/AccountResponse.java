package com.eventticketing.auth.api;

import com.eventticketing.auth.model.Role;
import com.eventticketing.auth.model.UserAccount;
import java.util.List;
import java.util.UUID;

/** Public view of an account. It never contains the password hash. */
public record AccountResponse(UUID id, String name, String email, List<Role> roles) {

    static AccountResponse from(UserAccount account) {
        return new AccountResponse(account.getId(), account.getName(), account.getEmail(),
                account.getRoles().stream().sorted().toList());
    }
}
