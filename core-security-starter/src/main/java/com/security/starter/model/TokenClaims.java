package com.security.starter.model;

import java.time.Instant;
import java.util.List;

/**
 * Immutable value object representing a decoded / issued JWT payload.
 */
public final class TokenClaims {

    private final String userId;
    private final String username;
    private final List<String> roles;
    private final Instant issuedAt;
    private final Instant expiry;

    public TokenClaims(String userId, String username, List<String> roles,
                       Instant issuedAt, Instant expiry) {
        this.userId    = userId;
        this.username  = username;
        this.roles     = List.copyOf(roles);
        this.issuedAt  = issuedAt;
        this.expiry    = expiry;
    }

    public String getUserId()        { return userId; }
    public String getUsername()      { return username; }
    public List<String> getRoles()   { return roles; }
    public Instant getIssuedAt()     { return issuedAt; }
    public Instant getExpiry()       { return expiry; }

    @Override
    public String toString() {
        return "TokenClaims{userId='" + userId + "', username='" + username +
               "', roles=" + roles + ", expiry=" + expiry + '}';
    }
}
