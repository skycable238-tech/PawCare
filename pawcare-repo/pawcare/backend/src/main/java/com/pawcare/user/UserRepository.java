package com.pawcare.user;

import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

public interface UserRepository {
    /** Saves a new user atomically. Returns false if the email is already registered. */
    boolean createIfEmailAbsent(User user);

    Optional<User> findById(String userId);

    Optional<User> findByEmail(String email);

    List<User> findAll();

    /** Reads, changes, and saves one user atomically, so concurrent changes are not lost. */
    Optional<User> update(String userId, UnaryOperator<User> change);
}
