package com.pawcare.user;

import com.google.api.core.ApiFuture;
import com.google.cloud.Timestamp;
import com.google.cloud.firestore.DocumentReference;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.UnaryOperator;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

/**
 * Collections: users/{userId}, and userEmails/{email} which reserves each email.
 * Firestore has no unique constraint, so the reservation is written in a transaction.
 */
@Repository
@ConditionalOnProperty(name = "pawcare.persistence", havingValue = "firestore", matchIfMissing = true)
public class FirestoreUserRepository implements UserRepository {

    private static final String USERS = "users";
    private static final String EMAILS = "userEmails";

    private final Firestore db;

    public FirestoreUserRepository(Firestore db) {
        this.db = db;
    }

    @Override
    public boolean createIfEmailAbsent(User user) {
        DocumentReference emailRef = db.collection(EMAILS).document(user.email());
        DocumentReference userRef = db.collection(USERS).document(user.userId());
        return await(db.runTransaction(tx -> {
            if (tx.get(emailRef).get().exists()) {
                return false;
            }
            tx.create(emailRef, Map.<String, Object>of("userId", user.userId()));
            tx.create(userRef, toMap(user));
            return true;
        }));
    }

    @Override
    public Optional<User> findById(String userId) {
        return fromSnapshot(await(db.collection(USERS).document(userId).get()));
    }

    @Override
    public Optional<User> findByEmail(String email) {
        DocumentSnapshot reservation = await(db.collection(EMAILS).document(email).get());
        if (!reservation.exists()) {
            return Optional.empty();
        }
        return findById(reservation.getString("userId"));
    }

    @Override
    public List<User> findAll() {
        return await(db.collection(USERS).get()).getDocuments().stream()
                .map(doc -> fromSnapshot(doc).orElseThrow())
                .toList();
    }

    @Override
    public Optional<User> update(String userId, UnaryOperator<User> change) {
        DocumentReference ref = db.collection(USERS).document(userId);
        return await(db.runTransaction(tx -> {
            Optional<User> current = fromSnapshot(tx.get(ref).get());
            Optional<User> updated = current.map(change);
            updated.ifPresent(user -> tx.set(ref, toMap(user)));
            return updated;
        }));
    }

    private static Map<String, Object> toMap(User u) {
        Map<String, Object> map = new HashMap<>();
        map.put("userId", u.userId());
        map.put("fullName", u.fullName());
        map.put("email", u.email());
        map.put("passwordHash", u.passwordHash());
        map.put("mobileNumber", u.mobileNumber());
        map.put("role", u.role().name());
        map.put("status", u.status().name());
        map.put("privacyConsentAt", toTimestamp(u.privacyConsentAt()));
        map.put("createdAt", toTimestamp(u.createdAt()));
        map.put("tokenVersion", u.tokenVersion());
        return map;
    }

    private static Optional<User> fromSnapshot(DocumentSnapshot d) {
        if (!d.exists()) {
            return Optional.empty();
        }
        return Optional.of(new User(
                d.getString("userId"),
                d.getString("fullName"),
                d.getString("email"),
                d.getString("passwordHash"),
                d.getString("mobileNumber"),
                Role.valueOf(d.getString("role")),
                UserStatus.valueOf(d.getString("status")),
                toInstant(d.getTimestamp("privacyConsentAt")),
                toInstant(d.getTimestamp("createdAt")),
                d.getLong("tokenVersion")));
    }

    private static Timestamp toTimestamp(Instant i) {
        return i == null ? null : Timestamp.ofTimeSecondsAndNanos(i.getEpochSecond(), i.getNano());
    }

    private static Instant toInstant(Timestamp t) {
        return t == null ? null : Instant.ofEpochSecond(t.getSeconds(), t.getNanos());
    }

    private static <T> T await(ApiFuture<T> future) {
        try {
            return future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new DataAccessFailure(e);
        } catch (ExecutionException e) {
            throw new DataAccessFailure(e);
        }
    }
}
