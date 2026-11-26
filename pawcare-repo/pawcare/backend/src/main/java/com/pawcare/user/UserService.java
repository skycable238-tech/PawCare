package com.pawcare.user;

import com.pawcare.common.ApiException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, PasswordEncoder encoder) {
        this.users = users;
        this.encoder = encoder;
    }

    public User create(String fullName, String email, String mobile, String password,
                       Role role, Instant consentAt) {
        Rules.checkPassword("password", password);
        User user = new User(UUID.randomUUID().toString(), fullName.trim(),
                Rules.normalizeEmail(email), encoder.encode(password),
                Rules.normalizeMobile(mobile), role, UserStatus.ACTIVE, consentAt, Instant.now(), 0);
        if (!users.createIfEmailAbsent(user)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists.",
                    java.util.Map.of("email", "This email is already registered."));
        }
        return user;
    }

    public List<User> list() {
        return users.findAll().stream()
                .sorted(Comparator.comparing(User::createdAt))
                .toList();
    }

    public User updateProfile(String userId, String fullName, String mobile) {
        return require(users.update(userId,
                u -> u.withProfile(fullName.trim(), Rules.normalizeMobile(mobile))));
    }

    public User changePassword(String userId, String currentPassword, String newPassword) {
        User user = require(users.findById(userId));
        if (!encoder.matches(currentPassword, user.passwordHash())) {
            throw ApiException.field("currentPassword", "Current password is incorrect.");
        }
        Rules.checkPassword("newPassword", newPassword);
        String hash = encoder.encode(newPassword);
        return require(users.update(userId, u -> u.withPasswordHash(hash)));
    }

    public User adminUpdate(String actorId, String userId, String fullName, String mobile,
                            Role role, UserStatus status) {
        User target = require(users.findById(userId));
        if (actorId.equals(userId) && (role != target.role() || status != target.status())) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "You cannot change your own role or deactivate your own account.");
        }
        User updated = require(users.update(userId, u -> u
                .withProfile(fullName.trim(), Rules.normalizeMobile(mobile))
                .withAccess(role, status)));
        log.info("Account updated: actor={} target={} role={} status={}", actorId, userId, role, status);
        return updated;
    }

    private static User require(java.util.Optional<User> user) {
        return user.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
    }
}
