package com.hospital.persistence;

import com.hospital.security.Role;
import com.hospital.security.User;
import com.hospital.security.UserFactory;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public class CsvUserRepository extends AbstractCsvRepository<User, String> {

    private static final List<String> HEADERS = List.of(
            "userId", "username", "passwordHash", "role", "active", "createdAt"
    );

    private final UserFactory userFactory;

    public CsvUserRepository(Path filePath, UserFactory userFactory) {
        super(filePath, new CsvCodec(), false);
        if (userFactory == null) {
            throw new IllegalArgumentException("UserFactory must not be null.");
        }
        this.userFactory = userFactory;
        loadAll();
    }

    @Override
    protected List<String> getHeaders() {
        return HEADERS;
    }

    @Override
    protected List<String> toRow(User user) {
        return List.of(
                user.getId(),
                user.getUsername(),
                user.getPasswordHash(),
                user.getRole().name(),
                Boolean.toString(user.isActive()),
                user.getCreatedAt().toString()
        );
    }

    @Override
    protected User fromRow(List<String> fields) {
        String userId = fields.get(0).trim();
        String username = fields.get(1).trim();
        String passwordHash = fields.get(2).trim();
        Role role = Role.valueOf(fields.get(3).trim());
        boolean active = Boolean.parseBoolean(fields.get(4).trim());
        LocalDateTime createdAt = fields.get(5).isBlank()
                ? LocalDateTime.now()
                : LocalDateTime.parse(fields.get(5).trim());

        User user = userFactory.createUser(userId, username, passwordHash, role);
        if (!active) {
            user.deactivate();
        }
        user.restoreAuditMetadata(createdAt, createdAt, 1L);
        return user;
    }

    @Override
    protected User copyEntity(User entity) {
        User copy = userFactory.createUser(
                entity.getId(),
                entity.getUsername(),
                entity.getPasswordHash(),
                entity.getRole()
        );
        if (!entity.isActive()) {
            copy.deactivate();
        }
        copy.restoreAuditMetadata(entity.getCreatedAt(), entity.getUpdatedAt(), entity.getVersion());
        return copy;
    }

    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String normalized = username.trim().toLowerCase();
        for (User user : cache.values()) {
            if (user.getUsername().toLowerCase().equals(normalized)) {
                return Optional.of(copyEntity(user));
            }
        }
        return Optional.empty();
    }
}
