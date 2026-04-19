package com.security.starter.filter;

import com.security.starter.model.TokenClaims;
import com.security.starter.properties.JwtProperties;
import com.security.starter.service.JwtService;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * Stateless JWT authentication filter.
 *
 * <p>For every request it:
 * <ol>
 *   <li>Extracts the Bearer token from the configured header.</li>
 *   <li>Validates it via {@link JwtService}.</li>
 *   <li>Populates the {@link org.springframework.security.core.context.SecurityContext}
 *       so downstream filters / controllers see an authenticated principal.</li>
 * </ol>
 *
 * <p>Invalid / missing tokens are silently ignored here; access-control decisions
 * are left to Spring Security's authorization machinery (which will produce 401/403
 * as appropriate via {@link com.security.starter.security.SecurityEntryPoint} and
 * {@link com.security.starter.security.CustomAccessDeniedHandler}).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final JwtService     jwtService;
    private final JwtProperties  jwtProperties;

    public JwtAuthenticationFilter(JwtService jwtService, JwtProperties jwtProperties) {
        this.jwtService    = jwtService;
        this.jwtProperties = jwtProperties;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = extractToken(request);

        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                TokenClaims claims = jwtService.validateAndExtract(token);
                setAuthentication(claims, request);

                log.info("[AUTH] user='{}' roles={} endpoint='{} {}'",
                        claims.getUsername(),
                        claims.getRoles(),
                        request.getMethod(),
                        request.getRequestURI());

            } catch (JwtException ex) {
                // Token is invalid – do not set authentication; Spring Security
                // will reject the request if the endpoint requires auth.
                log.debug("[AUTH] Rejected token for '{}': {}", request.getRequestURI(), ex.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }

    // ---------- helpers ----------

    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(jwtProperties.getTokenHeader());
        if (header != null && header.startsWith(jwtProperties.getTokenPrefix())) {
            return header.substring(jwtProperties.getTokenPrefix().length()).trim();
        }
        return null;
    }

    private void setAuthentication(TokenClaims claims, HttpServletRequest request) {
        List<SimpleGrantedAuthority> authorities = claims.getRoles().stream()
                .map(SimpleGrantedAuthority::new)
                .toList();

        // 1. Create a UserDetails object instead of just a String
        org.springframework.security.core.userdetails.User principal =
                new org.springframework.security.core.userdetails.User(
                        claims.getUsername(),
                        "", // password isn't needed for a stateless token
                        authorities
                );

        // 2. Pass the 'principal' object (not the username string)
        var auth = new UsernamePasswordAuthenticationToken(
                principal,
                null,
                authorities);

        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
