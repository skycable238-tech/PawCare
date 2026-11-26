package com.pawcare.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first Admin from environment variables. No credentials are in the code. */
@Component
public class AdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrap.class);

    private final UserRepository users;
    private final UserService service;
    private final String email;
    private final String password;
    private final String fullName;
    private final String mobile;

    public AdminBootstrap(UserRepository users, UserService service,
                          @Value("${pawcare.admin.email:}") String email,
                          @Value("${pawcare.admin.password:}") String password,
                          @Value("${pawcare.admin.full-name:Clinic Admin}") String fullName,
                          @Value("${pawcare.admin.mobile:}") String mobile) {
        this.users = users;
        this.service = service;
        this.email = email;
        this.password = password;
        this.fullName = fullName;
        this.mobile = mobile;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.isBlank()) {
            return;
        }
        if (!email.trim().matches(Rules.EMAIL) || !mobile.matches(Rules.MOBILE)) {
            throw new IllegalStateException(
                    "Set a valid PAWCARE_ADMIN_EMAIL and PAWCARE_ADMIN_MOBILE.");
        }
        if (users.findByEmail(Rules.normalizeEmail(email)).isEmpty()) {
            service.create(fullName, email, mobile, password, Role.ADMIN, null);
            log.info("First admin account created.");
        }
    }
}
