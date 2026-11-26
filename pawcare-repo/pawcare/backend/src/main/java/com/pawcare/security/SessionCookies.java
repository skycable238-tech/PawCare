package com.pawcare.security;

import com.pawcare.user.User;
import jakarta.servlet.http.HttpServletResponse;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** HttpOnly keeps the token away from page scripts; SameSite=Strict limits cross-site use. */
@Component
public class SessionCookies {

    public static final String NAME = "pawcare_session";

    private final JwtService jwt;
    private final boolean secure;

    public SessionCookies(JwtService jwt, @Value("${pawcare.cookie.secure:false}") boolean secure) {
        this.jwt = jwt;
        this.secure = secure;
    }

    public void start(HttpServletResponse response, User user) {
        write(response, jwt.issue(user), jwt.lifetime());
    }

    public void end(HttpServletResponse response) {
        write(response, "", Duration.ZERO);
    }

    private void write(HttpServletResponse response, String value, Duration maxAge) {
        ResponseCookie cookie = ResponseCookie.from(NAME, value)
                .httpOnly(true).secure(secure).sameSite("Strict").path("/api").maxAge(maxAge)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
