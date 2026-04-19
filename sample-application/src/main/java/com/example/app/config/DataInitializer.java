package com.example.app.config;

import com.example.app.model.AppUser;
import com.example.app.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * Seeds two demo users on startup when running with the H2 in-memory database.
 *
 * <pre>
 *   user  / password123  → ROLE_USER
 *   admin / admin123     → ROLE_USER + ROLE_ADMIN
 * </pre>
 *
 * Remove or gate behind a Spring profile in production.
 */
@Component
public class DataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository  = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.count() == 0) {
            userRepository.save(new AppUser(
                    "user",
                    passwordEncoder.encode("password123"),
                    Set.of("ROLE_USER")));

            userRepository.save(new AppUser(
                    "admin",
                    passwordEncoder.encode("admin123"),
                    Set.of("ROLE_USER", "ROLE_ADMIN")));

            log.info("[SEED] Created demo users: user / admin");
        }
    }
}
