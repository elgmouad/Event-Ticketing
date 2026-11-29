package com.eventticketing.auth.service;

import com.eventticketing.auth.model.Role;
import com.eventticketing.auth.model.UserAccount;
import com.eventticketing.auth.repository.UserAccountRepository;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.Locale;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Creates the first administrator from the environment, so that no password is stored in Git. */
@Component
public class AdministratorBootstrap implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AdministratorBootstrap.class);

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String email;
    private final String password;

    public AdministratorBootstrap(UserAccountRepository accounts, PasswordEncoder passwordEncoder, Clock clock,
            @Value("${auth.bootstrap.admin-email}") String email,
            @Value("${auth.bootstrap.admin-password}") String password) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.email = email.strip().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (email.isEmpty() || password.isEmpty()) {
            LOG.info("No administrator is configured.");
            return;
        }
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("The administrator password must have 12 to 72 characters.");
        }
        // An existing account is never changed: its password and roles stay as they are.
        if (!accounts.existsByEmail(email)) {
            accounts.save(new UserAccount("Administrator", email, passwordEncoder.encode(password),
                    Set.of(Role.ADMIN), clock.instant()));
            LOG.info("The administrator account was created.");
        }
    }
}
