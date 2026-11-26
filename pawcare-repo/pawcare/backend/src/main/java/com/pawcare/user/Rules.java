package com.pawcare.user;

import com.pawcare.common.ApiException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.regex.Pattern;

/** Shared field rules, so registration, admin, and profile forms validate the same way. */
public final class Rules {

    /** "/" is not allowed because the email is used as a Firestore document ID. */
    public static final String EMAIL = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9-]+(\\.[A-Za-z0-9-]+)+$";
    public static final String MOBILE = "^(09\\d{9}|\\+639\\d{9})$";

    private static final Pattern LETTER = Pattern.compile("[A-Za-z]");
    private static final Pattern DIGIT = Pattern.compile("\\d");

    private Rules() { }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public static String normalizeMobile(String mobile) {
        return mobile.startsWith("+63") ? "0" + mobile.substring(3) : mobile;
    }

    /** BCrypt only accepts up to 72 bytes. */
    public static void checkPassword(String field, String password) {
        if (password == null || password.length() < 8
                || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !LETTER.matcher(password).find() || !DIGIT.matcher(password).find()) {
            throw ApiException.field(field,
                    "Use 8 to 72 characters with at least one letter and one number.");
        }
    }
}
