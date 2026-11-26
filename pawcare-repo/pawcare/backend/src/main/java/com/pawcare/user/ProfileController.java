package com.pawcare.user;

import com.pawcare.security.SessionCookies;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** FR-006. The user ID always comes from the session, never from the request. */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    public record ProfileRequest(
            @NotBlank(message = "Full name is required.") @Size(max = 100, message = "Use 100 characters or fewer.")
            String fullName,
            @NotBlank(message = "Mobile number is required.")
            @Pattern(regexp = Rules.MOBILE, message = "Use a Philippine mobile number, e.g. 09171234567.")
            String mobileNumber) { }

    public record PasswordRequest(
            @NotBlank(message = "Current password is required.") String currentPassword,
            @NotBlank(message = "New password is required.") String newPassword) { }

    private final UserService service;
    private final SessionCookies cookies;

    public ProfileController(UserService service, SessionCookies cookies) {
        this.service = service;
        this.cookies = cookies;
    }

    @PutMapping
    public UserView update(@AuthenticationPrincipal User me, @Valid @RequestBody ProfileRequest body) {
        return UserView.of(service.updateProfile(me.userId(), body.fullName(), body.mobileNumber()));
    }

    @PutMapping("/password")
    public UserView changePassword(@AuthenticationPrincipal User me,
                                   @Valid @RequestBody PasswordRequest body,
                                   HttpServletResponse response) {
        User updated = service.changePassword(me.userId(), body.currentPassword(), body.newPassword());
        // Other sessions are now invalid; this one gets a fresh token.
        cookies.start(response, updated);
        return UserView.of(updated);
    }
}
