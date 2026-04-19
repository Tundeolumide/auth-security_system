package com.security.starter;

import com.security.starter.model.TokenClaims;
import com.security.starter.properties.JwtProperties;
import com.security.starter.service.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.List;

import static org.assertj.core.api.Assertions.*;

class JwtServiceTest {

    private JwtService   jwtService;
    private UserDetails  userDetails;
    private static final String USER_ID = "user-123";

    @BeforeEach
    void setUp() {
        JwtProperties props = new JwtProperties();
        props.setSecret("nOM9Tn/zqy1KlvipUHg7VkiEAkAGQDBLnBHGST2ko1E=");
        props.setExpirationMs(3_600_000L); // 1 hour
        props.setIssuer("test-issuer");

        jwtService = new JwtService(props);

        userDetails = User.builder()
                .username("testuser")
                .password("{noop}password")
                .authorities(
                        new SimpleGrantedAuthority("ROLE_USER"),
                        new SimpleGrantedAuthority("ROLE_ADMIN"))
                .build();
    }

    @Test
    @DisplayName("generates a non-blank token")
    void shouldGenerateToken() {
        String token = jwtService.generateToken(USER_ID, userDetails);
        assertThat(token).isNotBlank();
    }

    @Test
    @DisplayName("validates a freshly issued token")
    void shouldValidateToken() {
        String token = jwtService.generateToken(USER_ID, userDetails);
        assertThat(jwtService.isTokenValid(token)).isTrue();
    }

    @Test
    @DisplayName("extracts correct claims from token")
    void shouldExtractClaims() {
        String       token  = jwtService.generateToken(USER_ID, userDetails);
        TokenClaims  claims = jwtService.validateAndExtract(token);

        assertThat(claims.getUserId()).isEqualTo(USER_ID);
        assertThat(claims.getUsername()).isEqualTo("testuser");
        assertThat(claims.getRoles()).containsExactlyInAnyOrder("ROLE_USER", "ROLE_ADMIN");
        assertThat(claims.getExpiry()).isNotNull();
    }

    @Test
    @DisplayName("rejects a tampered token")
    void shouldRejectTamperedToken() {
        String token   = jwtService.generateToken(USER_ID, userDetails);
        String tampered = token.substring(0, token.lastIndexOf('.') + 1) + "invalidsignature";
        assertThat(jwtService.isTokenValid(tampered)).isFalse();
    }

    @Test
    @DisplayName("rejects a completely invalid token string")
    void shouldRejectGarbageToken() {
        assertThat(jwtService.isTokenValid("not.a.token")).isFalse();
    }

    @Test
    @DisplayName("rejects an expired token")
    void shouldRejectExpiredToken() {
        JwtProperties shortExpiry = new JwtProperties();
        shortExpiry.setSecret("nOM9Tn/zqy1KlvipUHg7VkiEAkAGQDBLnBHGST2ko1E=");
        shortExpiry.setExpirationMs(-1000L); // already expired

        JwtService expiredService = new JwtService(shortExpiry);
        String token = expiredService.generateToken(USER_ID, userDetails);

        assertThatThrownBy(() -> expiredService.validateAndExtract(token))
                .isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    @DisplayName("validateAndExtract throws JwtException for invalid token")
    void shouldThrowForInvalidToken() {
        assertThatThrownBy(() -> jwtService.validateAndExtract("bad.token.value"))
                .isInstanceOf(JwtException.class);
    }
}
