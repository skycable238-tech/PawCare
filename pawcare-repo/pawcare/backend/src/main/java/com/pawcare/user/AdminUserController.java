package com.pawcare.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** FR-005. SecurityConfig limits every /api/admin path to the ADMIN role. */
@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    public record CreateRequest(
            @NotBlank(message = "Full name is required.") @Size(max = 100, message = "Use 100 characters or fewer.")
            String fullName,
            @NotBlank(message = "Email is required.") @Size(max = 254, message = "Email is too long.")
            @Pattern(regexp = Rules.EMAIL, message = "Enter a valid email address.")
            String email,
            @NotBlank(message = "Mobile number is required.")
            @Pattern(regexp = Rules.MOBILE, message = "Use a Philippine mobile number, e.g. 09171234567.")
            String mobileNumber,
            @NotBlank(message = "Password is required.") String password,
            @NotNull(message = "Role is required.") Role role) { }

    public record UpdateRequest(
            @NotBlank(message = "Full name is required.") @Size(max = 100, message = "Use 100 characters or fewer.")
            String fullName,
            @NotBlank(message = "Mobile number is required.")
            @Pattern(regexp = Rules.MOBILE, message = "Use a Philippine mobile number, e.g. 09171234567.")
            String mobileNumber,
            @NotNull(message = "Role is required.") Role role,
            @NotNull(message = "Status is required.") UserStatus status) { }

    private static final Logger log = LoggerFactory.getLogger(AdminUserController.class);

    private final UserService service;

    public AdminUserController(UserService service) {
        this.service = service;
    }

    @GetMapping
    public List<UserView> list() {
        return service.list().stream().map(UserView::of).toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserView create(@AuthenticationPrincipal User me, @Valid @RequestBody CreateRequest body) {
        // No consent time: the user did not accept the privacy notice personally.
        User created = service.create(body.fullName(), body.email(), body.mobileNumber(),
                body.password(), body.role(), null);
        log.info("Account created: actor={} target={} role={}", me.userId(), created.userId(), created.role());
        return UserView.of(created);
    }

    @PutMapping("/{userId}")
    public UserView update(@AuthenticationPrincipal User me, @PathVariable("userId") String userId,
                           @Valid @RequestBody UpdateRequest body) {
        return UserView.of(service.adminUpdate(me.userId(), userId, body.fullName(),
                body.mobileNumber(), body.role(), body.status()));
    }
}
