package com.example.app.controller;

import com.example.app.controller.dto.UserSummary;
import com.example.app.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * GET /api/admin/users — requires ROLE_ADMIN.
 *
 * <p>Access is enforced at two levels:
 * <ul>
 *   <li>URL-level: {@code /api/admin/**} is locked to ROLE_ADMIN in
 *       {@link com.security.starter.config.SecurityAutoConfiguration}.</li>
 *   <li>Method-level: {@code @PreAuthorize} provides an additional,
 *       explicit guard that is visible at the call site.</li>
 * </ul>
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final UserRepository userRepository;

    public AdminController(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /**
     * Returns all registered users. Admin-only.
     */
    @GetMapping("/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<UserSummary>> listUsers() {
        List<UserSummary> users = userRepository.findAll()
                .stream()
                .map(UserSummary::from)
                .toList();
        return ResponseEntity.ok(users);
    }
}
