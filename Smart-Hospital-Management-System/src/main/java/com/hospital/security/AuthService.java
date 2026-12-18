package com.hospital.security;

import com.hospital.core.IdGenerator;
import com.hospital.exception.DuplicateRecordException;
import com.hospital.exception.EntityNotFoundException;
import com.hospital.exception.InvalidInputException;
import com.hospital.exception.UnauthorizedOperationException;
import com.hospital.persistence.Repository;
import com.hospital.validation.ValidationResult;
import com.hospital.validation.Validator;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AuthService {

    private final Repository<User, String> userRepository;
    private final UserFactory userFactory;
    private final Validator<User> userValidator;
    private final Map<String, UserSession> activeSessions = new LinkedHashMap<>();

    public AuthService(Repository<User, String> userRepository,
                       UserFactory userFactory,
                       Validator<User> userValidator) {
        if (userRepository == null || userFactory == null || userValidator == null) {
            throw new IllegalArgumentException("AuthService dependencies must not be null.");
        }
        this.userRepository = userRepository;
        this.userFactory = userFactory;
        this.userValidator = userValidator;
    }

        public User registerUser(String username, String rawPassword, Role role) {
        if (rawPassword == null || rawPassword.length() < 4) {
            throw new InvalidInputException("Password must be at least 4 characters long.");
        }
        String cleanUsername = username == null ? "" : username.trim();
        if (findByUsername(cleanUsername).isPresent()) {
            throw new DuplicateRecordException("Username already exists: " + cleanUsername);
        }

        List<String> existingIds = new ArrayList<>();
        for (User existing : userRepository.findAll()) {
            existingIds.add(existing.getId());
        }
        String nextId = IdGenerator.nextSequentialId("USR-", 1, 3, existingIds);
        String passwordHash = PasswordHasher.hash(rawPassword);
        User newUser = userFactory.createUser(nextId, cleanUsername, passwordHash, role);

        ValidationResult validation = userValidator.validate(newUser);
        if (!validation.isValid()) {
            throw new InvalidInputException(validation);
        }
        userRepository.save(newUser);
        return newUser;
    }

        public UserSession login(String username, String rawPassword) {
        if (username == null || username.isBlank() || rawPassword == null || rawPassword.isBlank()) {
            throw new UnauthorizedOperationException("Username and password are required.");
        }
        User user = findByUsername(username.trim())
                .orElseThrow(() -> new UnauthorizedOperationException("Invalid username or password."));
        if (!user.isActive()) {
            throw new UnauthorizedOperationException("User account is deactivated: " + user.getUsername());
        }
        if (!PasswordHasher.matches(rawPassword, user.getPasswordHash())) {
            throw new UnauthorizedOperationException("Invalid username or password.");
        }
        UserSession session = new UserSession(user);
        activeSessions.put(session.getSessionId(), session);
        return session;
    }

    public void logout(String sessionId) {
        if (sessionId == null) {
            return;
        }
        UserSession session = activeSessions.remove(sessionId);
        if (session != null) {
            session.invalidate();
        }
    }

    public boolean isSessionValid(UserSession session) {
        if (session == null || !session.isValid()) {
            return false;
        }
        UserSession tracked = activeSessions.get(session.getSessionId());
        return tracked != null && tracked.isValid();
    }

    public void deactivateUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new EntityNotFoundException("User", userId));
        user.deactivate();
        userRepository.save(user);
        for (UserSession session : activeSessions.values()) {
            if (session.getUser().getId().equals(userId)) {
                session.invalidate();
            }
        }
    }

    public Optional<User> findById(String userId) {
        return userRepository.findById(userId);
    }

    public Optional<User> findByUsername(String username) {
        if (username == null || username.isBlank()) {
            return Optional.empty();
        }
        String normalized = username.trim().toLowerCase();
        for (User user : userRepository.findAll()) {
            if (user.getUsername().toLowerCase().equals(normalized)) {
                return Optional.of(user);
            }
        }
        return Optional.empty();
    }

    public List<User> listAllUsers() {
        return userRepository.findAll();
    }
}
