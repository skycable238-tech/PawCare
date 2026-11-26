package com.pawcare.user;

import java.time.Instant;

/** What the API returns. It never contains the password hash. */
public record UserView(String userId, String fullName, String email, String mobileNumber,
                       Role role, UserStatus status, Instant createdAt) {

    public static UserView of(User u) {
        return new UserView(u.userId(), u.fullName(), u.email(), u.mobileNumber(),
                u.role(), u.status(), u.createdAt());
    }
}
