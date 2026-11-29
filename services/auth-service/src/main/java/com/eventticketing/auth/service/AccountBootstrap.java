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

/**
 * Creates the first accounts from the environment, so that no password is stored in Git: the administrator, and
 * optionally a demonstration organizer.
 */
@Component
public class AccountBootstrap implements ApplicationRunner {

    private static final Logger LOG = LoggerFactory.getLogger(AccountBootstrap.class);

    private final UserAccountRepository accounts;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final String adminEmail;
    private final String adminPassword;
    private final String organizerEmail;
    private final String organizerPassword;

    public AccountBootstrap(UserAccountRepository accounts, PasswordEncoder passwordEncoder, Clock clock,
            @Value("${auth.bootstrap.admin-email}") String adminEmail,
            @Value("${auth.bootstrap.admin-password}") String adminPassword,
            @Value("${auth.bootstrap.organizer-email}") String organizerEmail,
            @Value("${auth.bootstrap.organizer-password}") String organizerPassword) {
        this.accounts = accounts;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.organizerEmail = organizerEmail;
        this.organizerPassword = organizerPassword;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        create("Administrator", adminEmail, adminPassword, Set.of(Role.ADMIN));
        create("Demo Organizer", organizerEmail, organizerPassword, Set.of(Role.CUSTOMER, Role.ORGANIZER));
    }

    private void create(String name, String configuredEmail, String password, Set<Role> roles) {
        String email = configuredEmail.strip().toLowerCase(Locale.ROOT);
        if (email.isEmpty() || password.isEmpty()) {
            LOG.info("The account \"{}\" is not configured.", name);
            return;
        }
        if (password.length() < 12 || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("The password of \"" + name + "\" must have 12 to 72 characters.");
        }
        // An existing account is never changed: its password and roles stay as they are.
        if (!accounts.existsByEmail(email)) {
            accounts.save(new UserAccount(name, email, passwordEncoder.encode(password), roles, clock.instant()));
            LOG.info("The account \"{}\" was created.", name);
        }
    }
}
