package com.security.starter.service;

import com.security.starter.model.TokenClaims;
import com.security.starter.properties.JwtProperties;
import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Central service for JWT creation and validation.
 * Registered as a bean by {@link com.security.starter.config.SecurityAutoConfiguration}.
 */
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    private static final String CLAIM_USER_ID = "userId";
    private static final String CLAIM_ROLES   = "roles";

    private final JwtProperties properties;
    private final SecretKey      signingKey;

    public JwtService(JwtProperties properties) {
        this.properties = properties;
        this.signingKey  = buildKey(properties.getSecret());
    }

    // ---------- token generation ----------

    /**
     * Issues a signed JWT for the given user details.
     *
     * @param userId      application-level user identifier
     * @param userDetails Spring Security user (provides username + authorities)
     * @return compact, URL-safe JWT string
     */
    public String generateToken(String userId, UserDetails userDetails) {
        List<String> roles = userDetails.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .toList();

        Instant now    = Instant.now();
        Instant expiry = now.plusMillis(properties.getExpirationMs());

        return Jwts.builder()
                .issuer(properties.getIssuer())
                .subject(userDetails.getUsername())
                .claims(Map.of(CLAIM_USER_ID, userId, CLAIM_ROLES, roles))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    // ---------- token validation ----------

    /**
     * Validates the token and returns its claims.
     *
     * @param token raw JWT string (without Bearer prefix)
     * @return parsed {@link TokenClaims}
     * @throws JwtException on any validation failure
     */
    public TokenClaims validateAndExtract(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) claims.get(CLAIM_ROLES, List.class);

            return new TokenClaims(
                    claims.get(CLAIM_USER_ID, String.class),
                    claims.getSubject(),
                    roles != null ? roles : List.of(),
                    claims.getIssuedAt().toInstant(),
                    claims.getExpiration().toInstant()
            );
        } catch (ExpiredJwtException ex) {
            log.debug("JWT expired: {}", ex.getMessage());
            throw ex;
        } catch (SignatureException ex) {
            log.warn("JWT signature invalid: {}", ex.getMessage());
            throw ex;
        } catch (JwtException ex) {
            log.warn("JWT parse error: {}", ex.getMessage());
            throw ex;
        }
    }

    /**
     * Returns {@code true} if the token can be parsed, has a valid signature,
     * and has not yet expired.
     */
    public boolean isTokenValid(String token) {
        try {
            validateAndExtract(token);
            return true;
        } catch (JwtException e) {
            return false;
        }
    }

    // ---------- helpers ----------

    private static SecretKey buildKey(String secret) {
        // Try Base64-decoded first; fall back to raw UTF-8 bytes so that
        // plain-text secrets (common in dev/test) still work.
        try {
            byte[] decoded = Decoders.BASE64.decode(secret);
            if (decoded.length >= 32) {
                return Keys.hmacShaKeyFor(decoded);
            }
        } catch (IllegalArgumentException ignored) {
            // not valid Base64 – fall through
        }
        byte[] raw = secret.getBytes(StandardCharsets.UTF_8);
        if (raw.length < 32) {
            // pad to minimum length for HMAC-SHA256
            byte[] padded = new byte[32];
            System.arraycopy(raw, 0, padded, 0, raw.length);
            return Keys.hmacShaKeyFor(padded);
        }
        return Keys.hmacShaKeyFor(raw);
    }
}
