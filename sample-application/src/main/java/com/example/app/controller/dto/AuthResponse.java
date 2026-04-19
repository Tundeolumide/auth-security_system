package com.example.app.controller.dto;

import java.util.Set;

public record AuthResponse(
        String token,
        String userId,
        String username,
        Set<String> roles
) {}
