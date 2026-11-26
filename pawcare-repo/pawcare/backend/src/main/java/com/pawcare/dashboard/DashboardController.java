package com.pawcare.dashboard;

import com.pawcare.user.Role;
import com.pawcare.user.User;
import com.pawcare.user.UserService;
import com.pawcare.user.UserStatus;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** One endpoint per role; SecurityConfig enforces who may call each. */
@RestController
public class DashboardController {

    private final UserService service;

    public DashboardController(UserService service) {
        this.service = service;
    }

    @GetMapping("/api/owner/dashboard")
    public Map<String, Object> owner(@AuthenticationPrincipal User me) {
        return Map.of("fullName", me.fullName(), "email", me.email(),
                "mobileNumber", me.mobileNumber(), "memberSince", me.createdAt().toString());
    }

    @GetMapping("/api/vet/dashboard")
    public Map<String, Object> vet(@AuthenticationPrincipal User me) {
        return Map.of("fullName", me.fullName(), "email", me.email(),
                "mobileNumber", me.mobileNumber(), "staffSince", me.createdAt().toString());
    }

    @GetMapping("/api/admin/dashboard")
    public Map<String, Object> admin() {
        List<User> all = service.list();
        return Map.of(
                "totalUsers", all.size(),
                "owners", all.stream().filter(u -> u.role() == Role.OWNER).count(),
                "vets", all.stream().filter(u -> u.role() == Role.VET).count(),
                "admins", all.stream().filter(u -> u.role() == Role.ADMIN).count(),
                "inactive", all.stream().filter(u -> u.status() == UserStatus.INACTIVE).count());
    }
}
