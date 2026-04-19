package com.example.app.controller.dto;

import com.example.app.model.AppUser;
import java.time.Instant;
import java.util.Set;

public record UserSummary(
        String id,
        String username,
        Set<String> roles,
        boolean enabled,
        Instant createdAt
) {
    public static UserSummary from(AppUser user) {
        return new UserSummary(
                user.getId(),
                user.getUsername(),
                user.getRoles(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
