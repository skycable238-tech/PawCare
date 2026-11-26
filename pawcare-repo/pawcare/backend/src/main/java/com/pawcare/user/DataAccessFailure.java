package com.pawcare.user;

public class DataAccessFailure extends RuntimeException {
    public DataAccessFailure(Throwable cause) {
        super("Database operation failed", cause);
    }
}
