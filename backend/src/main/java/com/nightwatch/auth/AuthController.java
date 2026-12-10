package com.nightwatch.auth;

import com.nightwatch.audit.AuditService;
import com.nightwatch.config.JwtTokenService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.user.UserService;
import com.nightwatch.user.UserStore;
import com.nightwatch.user.dto.UserSummary;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final NightWatchProperties properties;
    private final AuditService auditService;

    public AuthController(
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            NightWatchProperties properties,
            AuditService auditService
    ) {
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.properties = properties;
        this.auditService = auditService;
    }

    @PostMapping("/login")
    public AuthTokenResponse login(@Valid @RequestBody LoginRequest request) {
        UserStore.UserEntity user = userService.findEntityByEmail(request.email())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!user.active() || !passwordEncoder.matches(request.password(), user.passwordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        String token = jwtTokenService.generateToken(user.userId(), user.email(), user.role().name());
        auditService.recordEvent(
                "AUTH-" + user.userId(),
                "USER_LOGIN",
                user.email(),
                null,
                null,
                "Successful login role=" + user.role()
        );
        return new AuthTokenResponse(
                token,
                "Bearer",
                properties.getSecurity().getJwtExpirationSeconds(),
                userService.toSummary(user)
        );
    }

    @GetMapping("/me")
    public UserSummary me(Authentication authentication) {
        return userService.getUserSummary(authentication.getName());
    }

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {
    }

    public record AuthTokenResponse(
            String accessToken,
            String tokenType,
            long expiresInSeconds,
            UserSummary user
    ) {
    }
}
