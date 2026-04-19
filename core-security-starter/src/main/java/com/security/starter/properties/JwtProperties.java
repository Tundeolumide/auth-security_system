package com.security.starter.properties;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalized configuration for JWT settings.
 * Consumers override these in their application.yml / application.properties.
 */
@ConfigurationProperties(prefix = "security.jwt")
public class JwtProperties {

    /**
     * Base64-encoded HMAC-SHA256 secret key (min 256 bits recommended).
     * Override in application.yml: security.jwt.secret=<your-secret>
     */
    private String secret = "default-secret-key-must-be-overridden-in-production-min-256-bits";

    /**
     * Token validity in milliseconds. Default: 1 hour.
     */
    private long expirationMs = 3_600_000L;

    /**
     * Token issuer claim value.
     */
    private String issuer = "core-security-starter";

    /**
     * Header name that carries the bearer token.
     */
    private String tokenHeader = "Authorization";

    /**
     * Prefix expected before the token value in the header.
     */
    private String tokenPrefix = "Bearer ";

    // ---------- getters / setters ----------

    public String getSecret() {
        return secret;
    }

    public void setSecret(String secret) {
        this.secret = secret;
    }

    public long getExpirationMs() {
        return expirationMs;
    }

    public void setExpirationMs(long expirationMs) {
        this.expirationMs = expirationMs;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getTokenHeader() {
        return tokenHeader;
    }

    public void setTokenHeader(String tokenHeader) {
        this.tokenHeader = tokenHeader;
    }

    public String getTokenPrefix() {
        return tokenPrefix;
    }

    public void setTokenPrefix(String tokenPrefix) {
        this.tokenPrefix = tokenPrefix;
    }
}
