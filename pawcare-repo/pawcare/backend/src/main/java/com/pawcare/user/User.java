package com.pawcare.user;

import java.time.Instant;

/**
 * USER entity (SRS Figure 1). tokenVersion invalidates sessions: any token issued
 * with an older number is rejected.
 */
public record User(
        String userId,
        String fullName,
        String email,
        String passwordHash,
        String mobileNumber,
        Role role,
        UserStatus status,
        Instant privacyConsentAt,
        Instant createdAt,
        long tokenVersion) {

    public User withProfile(String newName, String newMobile) {
        return new User(userId, newName, email, passwordHash, newMobile, role, status,
                privacyConsentAt, createdAt, tokenVersion);
    }

    public User withPasswordHash(String newHash) {
        return new User(userId, fullName, email, newHash, mobileNumber, role, status,
                privacyConsentAt, createdAt, tokenVersion + 1);
    }

    public User withAccess(Role newRole, UserStatus newStatus) {
        boolean changed = newRole != role || newStatus != status;
        return new User(userId, fullName, email, passwordHash, mobileNumber, newRole, newStatus,
                privacyConsentAt, createdAt, changed ? tokenVersion + 1 : tokenVersion);
    }

    public User withSessionsRevoked() {
        return new User(userId, fullName, email, passwordHash, mobileNumber, role, status,
                privacyConsentAt, createdAt, tokenVersion + 1);
    }
}
