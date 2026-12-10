package com.judoclub.constantine.config;

import com.judoclub.constantine.entity.Role;
import com.judoclub.constantine.entity.User;
import com.judoclub.constantine.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Creates the first administrator in every profile, but only when no ADMIN exists yet and
 * both ADMIN_EMAIL and ADMIN_PASSWORD are set. Once an admin exists, the variables can be removed.
 * In dev profiles only, a single existing admin may be reset intentionally with the same bootstrap values.
 */
@Component
@Order(1)
public class AdminBootstrap implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Environment environment;
    private final String email;
    private final String password;

    @Autowired
    public AdminBootstrap(UserRepository users, PasswordEncoder passwordEncoder, Environment environment,
                          @Value("${app.bootstrap-admin.email:}") String email,
                          @Value("${app.bootstrap-admin.password:}") String password) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.email = email;
        this.password = password;
    }

    public AdminBootstrap(UserRepository users, PasswordEncoder passwordEncoder,
                          String email, String password, boolean resetExisting, Environment environment) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.environment = environment;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureAdmin(email, password);
    }

    /** @return true if an admin was created or reset */
    @Transactional
    public boolean ensureAdmin(String email, String password) {
        return ensureAdmin(email, password, false);
    }

    @Transactional
    public boolean ensureAdmin(String email, String password, boolean resetExisting) {
        List<User> existingAdmins = users.findByRole(Role.ADMIN);
        if (existingAdmins == null) {
            existingAdmins = List.of();
        }
        if (!existingAdmins.isEmpty() && !resetExisting) {
            return false;
        }

        if (resetExisting) {
            if (!isDevProfile()) {
                throw new IllegalStateException("Admin reset is only allowed in the dev profile");
            }
            if (existingAdmins.size() != 1) {
                throw new IllegalStateException("Admin reset requires exactly one existing ADMIN account");
            }
        }

        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            log.warn("No administrator exists. Set ADMIN_EMAIL and ADMIN_PASSWORD to create one at startup.");
            return false;
        }
        if (password.length() < 8) {
            throw new IllegalStateException("ADMIN_PASSWORD must contain at least 8 characters");
        }
        if (!resetExisting && users.existsByEmailIgnoreCase(email)) {
            throw new IllegalStateException("ADMIN_EMAIL belongs to an existing non-admin user: " + email);
        }

        User admin = existingAdmins.isEmpty() ? User.builder()
                .firstName("Admin")
                .lastName("Judo Club")
                .email(email.trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(password))
                .role(Role.ADMIN)
                .build() : existingAdmins.get(0);

        if (resetExisting) {
            admin.setEmail(email.trim().toLowerCase());
            admin.setPasswordHash(passwordEncoder.encode(password));
            users.save(admin);
            log.info("Reset admin account to {}", email);
            return true;
        }

        admin.setEmail(email.trim().toLowerCase());
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Created initial administrator {}", email);
        return true;
    }

    private boolean isDevProfile() {
        return environment != null && java.util.Arrays.asList(environment.getActiveProfiles()).contains("dev");
    }
}
