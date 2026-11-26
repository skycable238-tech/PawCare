package com.pawcare.auth;

import com.pawcare.common.ApiException;
import com.pawcare.security.SessionCookies;
import com.pawcare.user.Role;
import com.pawcare.user.Rules;
import com.pawcare.user.User;
import com.pawcare.user.UserRepository;
import com.pawcare.user.UserService;
import com.pawcare.user.UserStatus;
import com.pawcare.user.UserView;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-001, FR-002, FR-004. */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    /** There is no role field: public registration always creates an OWNER. */
    public record RegisterRequest(
            @NotBlank(message = "Full name is required.") @Size(max = 100, message = "Use 100 characters or fewer.")
            String fullName,
            @NotBlank(message = "Email is required.") @Size(max = 254, message = "Email is too long.")
            @Pattern(regexp = Rules.EMAIL, message = "Enter a valid email address.")
            String email,
            @NotBlank(message = "Mobile number is required.")
            @Pattern(regexp = Rules.MOBILE, message = "Use a Philippine mobile number, e.g. 09171234567.")
            String mobileNumber,
            @NotBlank(message = "Password is required.") String password,
            @AssertTrue(message = "You must accept the privacy notice.") boolean privacyConsent) { }

    public record LoginRequest(
            @NotBlank(message = "Email is required.") @Size(max = 254, message = "Email is too long.")
            String email,
            @NotBlank(message = "Password is required.") String password) { }

    private static final String BAD_LOGIN = "Invalid email or password.";

    private final UserService service;
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final LoginThrottle throttle;
    private final SessionCookies cookies;
    /** Compared when the email is unknown, so both cases take similar time. */
    private final String dummyHash;

    public AuthController(UserService service, UserRepository users, PasswordEncoder encoder,
                          LoginThrottle throttle, SessionCookies cookies) {
        this.service = service;
        this.users = users;
        this.encoder = encoder;
        this.throttle = throttle;
        this.cookies = cookies;
        this.dummyHash = encoder.encode(UUID.randomUUID().toString());
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public UserView register(@Valid @RequestBody RegisterRequest body) {
        return UserView.of(service.create(body.fullName(), body.email(), body.mobileNumber(),
                body.password(), Role.OWNER, Instant.now()));
    }

    @PostMapping("/login")
    public UserView login(@Valid @RequestBody LoginRequest body, HttpServletResponse response) {
        String email = Rules.normalizeEmail(body.email());
        if (throttle.isBlocked(email)) {
            throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed attempts. Try again in 15 minutes.");
        }
        // An email that fails the pattern cannot be registered (and may not be a safe document ID).
        User user = email.matches(Rules.EMAIL) ? users.findByEmail(email).orElse(null) : null;
        boolean tooLong = body.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72;
        boolean matches = !tooLong
                && encoder.matches(body.password(), user == null ? dummyHash : user.passwordHash());
        if (user == null || !matches) {
            throttle.recordFailure(email);
            throw new ApiException(HttpStatus.UNAUTHORIZED, BAD_LOGIN);
        }
        if (user.status() != UserStatus.ACTIVE) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "This account is deactivated. Contact the clinic.");
        }
        throttle.reset(email);
        cookies.start(response, user);
        return UserView.of(user);
    }

    @GetMapping("/me")
    public UserView me(@AuthenticationPrincipal User me) {
        return UserView.of(me);
    }

    /** Ends the session on the server too: a copied token stops working. */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal User me, HttpServletResponse response) {
        if (me != null) {
            users.update(me.userId(), User::withSessionsRevoked);
        }
        cookies.end(response);
    }
}
