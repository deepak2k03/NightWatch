package com.nightwatch.auth;

import com.nightwatch.audit.AuditService;
import com.nightwatch.common.Role;
import com.nightwatch.config.JwtTokenService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.config.SecurityConfig;
import com.nightwatch.user.UserController;
import com.nightwatch.user.UserService;
import com.nightwatch.user.UserStore;
import com.nightwatch.user.dto.UserSummary;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AuthController.class, UserController.class})
@Import({SecurityConfig.class, JwtTokenService.class})
@EnableConfigurationProperties(NightWatchProperties.class)
@ActiveProfiles("test")
class AuthAndUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenService jwtTokenService;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private AuditService auditService;

    @Test
    void loginReturnsJwtForActiveUserAndRejectsBadPassword() throws Exception {
        String hash = passwordEncoder.encode("correct-horse-battery");
        var entity = new UserStore.UserEntity(
                "USR-1", "eng@nightwatch.local", "On-Call Engineer",
                hash, Role.ENGINEER, null, true, Instant.now(), Instant.now()
        );
        var summary = new UserSummary("USR-1", "eng@nightwatch.local", "On-Call Engineer", Role.ENGINEER, null, true, entity.createdAt());

        when(userService.findEntityByEmail("eng@nightwatch.local")).thenReturn(Optional.of(entity));
        when(userService.toSummary(entity)).thenReturn(summary);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"eng@nightwatch.local","password":"correct-horse-battery"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ENGINEER"));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"eng@nightwatch.local","password":"wrong-password"}
                                """))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void restrictsUserCreationToAdminOnly() throws Exception {
        String engToken = jwtTokenService.generateToken("USR-1", "eng@nightwatch.local", "ENGINEER");
        String adminToken = jwtTokenService.generateToken("USR-0", "admin@nightwatch.local", "ADMIN");
        var created = new UserSummary("USR-2", "new@nightwatch.local", "New User", Role.VIEWER, null, true, Instant.now());

        when(userService.createUser(any(), eq("USR-0"))).thenReturn(created);
        when(userService.getUserSummary("USR-1")).thenReturn(
                new UserSummary("USR-1", "eng@nightwatch.local", "On-Call Engineer", Role.ENGINEER, null, true, Instant.now())
        );

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + engToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("eng@nightwatch.local"));

        String createBody = """
                {"email":"new@nightwatch.local","fullName":"New User","password":"secure-password-123","role":"VIEWER"}
                """;
        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + engToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value("USR-2"));
    }
}
