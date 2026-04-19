package com.example.app.service;

import com.example.app.controller.dto.AuthRequest;
import com.example.app.controller.dto.AuthResponse;
import com.example.app.controller.dto.RegisterRequest;
import com.example.app.model.AppUser;
import com.example.app.repository.UserRepository;
import com.security.starter.service.JwtService;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Service
public class AuthService {

    private final AuthenticationManager authManager;
    private final PasswordEncoder       passwordEncoder;
    private final JwtService            jwtService;
    private final UserRepository        userRepository;

    public AuthService(AuthenticationManager authManager,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       UserRepository userRepository) {
        this.authManager     = authManager;
        this.passwordEncoder = passwordEncoder;
        this.jwtService      = jwtService;
        this.userRepository  = userRepository;
    }

    /**
     * Authenticates the user and issues a JWT.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(AuthRequest request) {
        Authentication auth = authManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        request.username(), request.password()));

        UserDetails userDetails = (UserDetails) auth.getPrincipal();

        AppUser appUser = userRepository.findByUsername(userDetails.getUsername())
                .orElseThrow();

        String token = jwtService.generateToken(appUser.getId(), userDetails);
        return new AuthResponse(token, appUser.getId(), appUser.getUsername(), appUser.getRoles());
    }

    /**
     * Registers a new user with {@code ROLE_USER} by default.
     */
    @Transactional
    public void register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new IllegalArgumentException("Username already taken: " + request.username());
        }

        Set<String> roles = (request.admin() != null && request.admin())
                ? Set.of("ROLE_USER", "ROLE_ADMIN")
                : Set.of("ROLE_USER");

        AppUser user = new AppUser(
                request.username(),
                passwordEncoder.encode(request.password()),
                roles);

        userRepository.save(user);
    }
}
