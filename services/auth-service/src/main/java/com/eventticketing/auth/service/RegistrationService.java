package com.eventticketing.auth.service;

import com.eventticketing.auth.model.Role;
import com.eventticketing.auth.model.UserAccount;
import com.eventticketing.auth.repository.UserAccountRepository;
import java.time.Clock;
import java.util.Locale;
import java.util.Set;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class RegistrationService {

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public RegistrationService(UserAccountRepository accounts, PasswordEncoder passwordEncoder, Clock clock) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** Creates an account with the CUSTOMER role only. Other roles are never taken from the request. */
    public UserAccount register(String name, String email, String password) {
        String normalizedEmail = email.toLowerCase(Locale.ROOT);
        if (accounts.existsByEmail(normalizedEmail)) {
            throw new EmailAlreadyRegisteredException();
        }
        UserAccount account = new UserAccount(name.strip(), normalizedEmail, passwordEncoder.encode(password),
                Set.of(Role.CUSTOMER), clock.instant());
        try {
            return accounts.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            // Two simultaneous requests can both pass the check above; the unique constraint decides.
            if (accounts.existsByEmail(normalizedEmail)) {
                throw new EmailAlreadyRegisteredException();
            }
            throw exception;
        }
    }
}
