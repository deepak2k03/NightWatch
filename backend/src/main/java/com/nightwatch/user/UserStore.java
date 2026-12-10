package com.nightwatch.user;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.nightwatch.common.Role;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Repository
public class UserStore {

    private final CqlSession session;
    private final PreparedStatement insertEmailLookupLwt;
    private final PreparedStatement insertUser;
    private final PreparedStatement selectById;
    private final PreparedStatement selectByEmail;
    private final PreparedStatement selectAllUsers;
    private final PreparedStatement updateActive;

    public UserStore(CqlSession session) {
        this.session = session;
        this.insertEmailLookupLwt = session.prepare(
                "INSERT INTO users_by_email (email, user_id) VALUES (?, ?) IF NOT EXISTS"
        );
        this.insertUser = session.prepare(
                "INSERT INTO users_by_id (user_id, email, full_name, password_hash, role, telegram_chat_id, active, created_at, updated_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectById = session.prepare(
                "SELECT user_id, email, full_name, password_hash, role, telegram_chat_id, active, created_at, updated_at " +
                        "FROM users_by_id WHERE user_id = ?"
        );
        this.selectByEmail = session.prepare(
                "SELECT user_id FROM users_by_email WHERE email = ?"
        );
        this.selectAllUsers = session.prepare(
                "SELECT user_id, email, full_name, password_hash, role, telegram_chat_id, active, created_at, updated_at " +
                        "FROM users_by_id LIMIT 200"
        );
        this.updateActive = session.prepare(
                "UPDATE users_by_id SET active = ?, updated_at = ? WHERE user_id = ?"
        );
    }

    public boolean tryReserveEmail(String normalizedEmail, String userId) {
        ResultSet rs = session.execute(insertEmailLookupLwt.bind(normalizedEmail, userId));
        return rs.wasApplied();
    }

    public void saveUser(UserEntity user) {
        session.execute(insertUser.bind(
                user.userId(),
                user.email(),
                user.fullName(),
                user.passwordHash(),
                user.role().name(),
                user.telegramChatId(),
                user.active(),
                user.createdAt(),
                user.updatedAt()
        ));
    }

    public Optional<UserEntity> findById(String userId) {
        Row row = session.execute(selectById.bind(userId)).one();
        return row == null ? Optional.empty() : Optional.of(map(row));
    }

    public Optional<UserEntity> findByEmail(String normalizedEmail) {
        Row idx = session.execute(selectByEmail.bind(normalizedEmail)).one();
        if (idx == null) {
            return Optional.empty();
        }
        String userId = idx.getString("user_id");
        return userId == null ? Optional.empty() : findById(userId);
    }

    public List<UserEntity> findAll() {
        List<UserEntity> users = new ArrayList<>();
        for (Row row : session.execute(selectAllUsers.bind())) {
            users.add(map(row));
        }
        return users;
    }

    public void updateActive(String userId, boolean active) {
        session.execute(updateActive.bind(active, Instant.now(), userId));
    }

    private UserEntity map(Row row) {
        return new UserEntity(
                row.getString("user_id"),
                row.getString("email"),
                row.getString("full_name"),
                row.getString("password_hash"),
                Role.valueOf(row.getString("role")),
                row.getString("telegram_chat_id"),
                row.getBoolean("active"),
                row.getInstant("created_at"),
                row.getInstant("updated_at")
        );
    }

    public record UserEntity(
            String userId,
            String email,
            String fullName,
            String passwordHash,
            Role role,
            String telegramChatId,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
    }
}
