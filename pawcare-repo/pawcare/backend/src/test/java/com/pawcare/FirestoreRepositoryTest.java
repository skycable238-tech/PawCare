package com.pawcare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.cloud.firestore.Firestore;
import com.pawcare.config.FirestoreConfig;
import com.pawcare.user.FirestoreUserRepository;
import com.pawcare.user.Role;
import com.pawcare.user.User;
import com.pawcare.user.UserStatus;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/** Exercises the real Firestore code against the emulator. Skipped when none is running. */
@EnabledIfEnvironmentVariable(named = "FIRESTORE_EMULATOR_HOST", matches = ".+")
class FirestoreRepositoryTest {

    private static User user(String email) {
        return new User(UUID.randomUUID().toString(), "Test", email, "hash", "09171234567",
                Role.OWNER, UserStatus.ACTIVE, Instant.now(), Instant.now(), 0);
    }

    @Test
    void savesReadsUpdatesAndRejectsDuplicateEmail() throws Exception {
        try (Firestore db = new FirestoreConfig().firestore()) {
            FirestoreUserRepository repository = new FirestoreUserRepository(db);
            String email = UUID.randomUUID() + "@test.local";
            User first = user(email);

            assertTrue(repository.createIfEmailAbsent(first));
            assertFalse(repository.createIfEmailAbsent(user(email)));
            assertEquals(first.userId(), repository.findByEmail(email).orElseThrow().userId());

            repository.update(first.userId(), User::withSessionsRevoked);
            assertEquals(1, repository.findById(first.userId()).orElseThrow().tokenVersion());
        }
    }
}
