package com.nightwatch.user;

import com.nightwatch.audit.AuditService;
import com.nightwatch.common.ResourceNotFoundException;
import com.nightwatch.common.Role;
import com.nightwatch.user.dto.CreateUserRequest;
import com.nightwatch.user.dto.UserSummary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    private final UserStore userStore;
    private final PasswordEncoder passwordEncoder;
    private final AuditService auditService;

    public UserService(
            UserStore userStore,
            PasswordEncoder passwordEncoder,
            AuditService auditService
    ) {
        this.userStore = userStore;
        this.passwordEncoder = passwordEncoder;
        this.auditService = auditService;
    }

    public UserSummary createUser(CreateUserRequest req, String actor) {
        String email = req.email().trim().toLowerCase();
        String userId = "USR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        if (!userStore.tryReserveEmail(email, userId)) {
            throw new IllegalArgumentException("User already exists with email: " + email);
        }
        Instant now = Instant.now();
        String hash = passwordEncoder.encode(req.password());
        UserStore.UserEntity entity = new UserStore.UserEntity(
                userId,
                email,
                req.fullName().trim(),
                hash,
                req.role(),
                req.telegramChatId() == null ? null : req.telegramChatId().trim(),
                true,
                now,
                now
        );
        userStore.saveUser(entity);
        auditService.recordEvent(
                "ADMIN-USER-" + userId,
                "USER_CREATED",
                actor,
                null,
                req.role().name(),
                "Created user email=" + email + " role=" + req.role()
        );
        return toSummary(entity);
    }

    public void ensureBootstrapAdmin(String emailRaw, String rawPassword) {
        if (emailRaw == null || emailRaw.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            return;
        }
        String email = emailRaw.trim().toLowerCase();
        if (userStore.findByEmail(email).isPresent()) {
            return;
        }
        createUser(new CreateUserRequest(email, "NightWatch Administrator", rawPassword, Role.ADMIN, null), "bootstrap");
    }

    public List<UserSummary> listUsers() {
        return userStore.findAll().stream()
                .map(this::toSummary)
                .sorted(Comparator.comparing(UserSummary::email))
                .toList();
    }

    public UserSummary getUserSummary(String userId) {
        return userStore.findById(userId)
                .map(this::toSummary)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
    }

    public Optional<UserStore.UserEntity> findEntityById(String userId) {
        return userStore.findById(userId);
    }

    public Optional<UserStore.UserEntity> findEntityByEmail(String email) {
        return userStore.findByEmail(email.trim().toLowerCase());
    }

    public UserSummary updateUserStatus(String userId, boolean active, String actor) {
        UserStore.UserEntity existing = userStore.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + userId));
        userStore.updateActive(userId, active);
        auditService.recordEvent(
                "ADMIN-USER-" + userId,
                "USER_STATUS_UPDATED",
                actor,
                String.valueOf(existing.active()),
                String.valueOf(active),
                "Updated active=" + active + " for user=" + existing.email()
        );
        return getUserSummary(userId);
    }

    public UserSummary toSummary(UserStore.UserEntity entity) {
        return new UserSummary(
                entity.userId(),
                entity.email(),
                entity.fullName(),
                entity.role(),
                entity.telegramChatId(),
                entity.active(),
                entity.createdAt()
        );
    }
}
