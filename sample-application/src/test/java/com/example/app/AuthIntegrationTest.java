package com.example.app;

import com.example.app.controller.dto.AuthRequest;
import com.example.app.controller.dto.AuthResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Full-stack integration tests using MockMvc.
 *
 * <p>Covers:
 * <ul>
 *   <li>Login flow (happy path + bad credentials)</li>
 *   <li>GET /api/public/health  — no auth</li>
 *   <li>GET /api/user/me        — requires auth</li>
 *   <li>GET /api/admin/users    — requires ROLE_ADMIN</li>
 * </ul>
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired MockMvc      mockMvc;
    @Autowired ObjectMapper objectMapper;

    // ── helpers ──────────────────────────────────────────────────────────────

    private String loginAndGetToken(String username, String password) throws Exception {
        AuthRequest req = new AuthRequest(username, password);

        MvcResult result = mockMvc.perform(
                        post("/api/auth/login")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        AuthResponse response = objectMapper.readValue(
                result.getResponse().getContentAsString(), AuthResponse.class);
        return response.token();
    }

    // ── public endpoint ───────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/public/health")
    class HealthEndpoint {

        @Test
        @DisplayName("returns 200 without any token")
        void shouldReturnUpWithoutAuth() throws Exception {
            mockMvc.perform(get("/api/public/health"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"));
        }
    }

    // ── authentication ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("POST /api/auth/login")
    class LoginEndpoint {

        @Test
        @DisplayName("returns JWT for valid credentials")
        void shouldReturnTokenForValidCredentials() throws Exception {
            AuthRequest req = new AuthRequest("user", "password123");

            mockMvc.perform(
                            post("/api/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token", not(emptyOrNullString())))
                    .andExpect(jsonPath("$.username").value("user"))
                    .andExpect(jsonPath("$.roles", hasItem("ROLE_USER")));
        }

        @Test
        @DisplayName("returns 401 for wrong password")
        void shouldReturn401ForBadCredentials() throws Exception {
            AuthRequest req = new AuthRequest("user", "wrong-password");

            mockMvc.perform(
                            post("/api/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.error").value("Unauthorized"));
        }

        @Test
        @DisplayName("returns 400 when request body is invalid")
        void shouldReturn400ForBlankUsername() throws Exception {
            String badBody = """
                    {"username": "", "password": "secret"}
                    """;

            mockMvc.perform(
                            post("/api/auth/login")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(badBody))
                    .andExpect(status().isBadRequest());
        }
    }

    // ── user endpoint ─────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/user/me")
    class UserMeEndpoint {

        @Test
        @DisplayName("returns profile for authenticated user")
        void shouldReturnProfileWhenAuthenticated() throws Exception {
            String token = loginAndGetToken("user", "password123");

            mockMvc.perform(
                            get("/api/user/me")
                                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.username").value("user"))
                    .andExpect(jsonPath("$.roles", hasItem("ROLE_USER")));
        }

        @Test
        @DisplayName("returns 401 when no token provided")
        void shouldReturn401WhenNoToken() throws Exception {
            mockMvc.perform(get("/api/user/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }

        @Test
        @DisplayName("returns 401 for malformed token")
        void shouldReturn401ForMalformedToken() throws Exception {
            mockMvc.perform(
                            get("/api/user/me")
                                    .header("Authorization", "Bearer not.a.jwt"))
                    .andExpect(status().isUnauthorized());
        }
    }

    // ── admin endpoint ────────────────────────────────────────────────────────

    @Nested
    @DisplayName("GET /api/admin/users")
    class AdminUsersEndpoint {

        @Test
        @DisplayName("returns user list for ROLE_ADMIN")
        void shouldReturnUsersForAdmin() throws Exception {
            String token = loginAndGetToken("admin", "admin123");

            mockMvc.perform(
                            get("/api/admin/users")
                                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", not(empty())))
                    .andExpect(jsonPath("$[*].username", hasItem("admin")));
        }

        @Test
        @DisplayName("returns 403 when authenticated as ROLE_USER only")
        void shouldReturn403ForRegularUser() throws Exception {
            String token = loginAndGetToken("user", "password123");

            mockMvc.perform(
                            get("/api/admin/users")
                                    .header("Authorization", "Bearer " + token))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }

        @Test
        @DisplayName("returns 401 when unauthenticated")
        void shouldReturn401WhenUnauthenticated() throws Exception {
            mockMvc.perform(get("/api/admin/users"))
                    .andExpect(status().isUnauthorized());
        }
    }
}
