package com.security.starter.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.security.starter.filter.JwtAuthenticationFilter;
import com.security.starter.properties.JwtProperties;
import com.security.starter.security.CustomAccessDeniedHandler;
import com.security.starter.security.SecurityEntryPoint;
import com.security.starter.service.JwtService;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * Spring Boot auto-configuration entry point for the core-security-starter.
 *
 * <p>Registers all security infrastructure beans when the consuming application
 * is a web application and no conflicting beans already exist.
 *
 * <p>Design decisions:
 * <ul>
 *   <li>All beans are {@code @ConditionalOnMissingBean} so consuming applications
 *       can override individual pieces without disabling the whole starter.</li>
 *   <li>Session creation is STATELESS — the starter targets REST APIs only.</li>
 *   <li>CSRF is disabled because stateless JWT APIs do not need it; re-enable
 *       if the consumer also serves browser forms.</li>
 *   <li>Public endpoints are defined via a permissive pattern. The consumer
 *       can narrow them by providing their own {@link SecurityFilterChain} bean
 *       with a higher {@code @Order}.</li>
 * </ul>
 */
@AutoConfiguration
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableWebSecurity
@EnableMethodSecurity
@EnableConfigurationProperties(JwtProperties.class)
public class SecurityAutoConfiguration {

    // ---------- core beans ----------

    @Bean
    @ConditionalOnMissingBean
    public JwtService jwtService(JwtProperties jwtProperties) {
        return new JwtService(jwtProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public JwtAuthenticationFilter jwtAuthenticationFilter(JwtService jwtService,
                                                            JwtProperties jwtProperties) {
        return new JwtAuthenticationFilter(jwtService, jwtProperties);
    }

    @Bean
    @ConditionalOnMissingBean
    public SecurityEntryPoint securityEntryPoint(ObjectMapper objectMapper) {
        return new SecurityEntryPoint(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public CustomAccessDeniedHandler customAccessDeniedHandler(ObjectMapper objectMapper) {
        return new CustomAccessDeniedHandler(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    @ConditionalOnMissingBean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration authConfig) throws Exception {
        return authConfig.getAuthenticationManager();
    }

    // ---------- security filter chain ----------

    @Bean
    @ConditionalOnMissingBean(SecurityFilterChain.class)
    public SecurityFilterChain defaultSecurityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtFilter,
            SecurityEntryPoint entryPoint,
            CustomAccessDeniedHandler accessDeniedHandler) throws Exception {

        http
            // Stateless REST — no CSRF needed
            .csrf(AbstractHttpConfigurer::disable)

            // Stateless sessions — JWTs carry all state
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            // Exception handling
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(entryPoint)
                .accessDeniedHandler(accessDeniedHandler))

            // URL-level access control defaults.
            // The consumer SHOULD override this bean with their own filter chain
            // to add application-specific rules.
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/public/**").permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .anyRequest().authenticated())

            // JWT filter runs before the standard username/password filter
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
