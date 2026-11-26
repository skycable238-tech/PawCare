package com.pawcare;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pawcare.user.User;
import com.pawcare.user.UserRepository;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

/**
 * Runs the real web and security layers over HTTP. Only the database is replaced
 * by a test double, so this does NOT test Firestore itself.
 * Values below exist only inside the test run.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "pawcare.persistence=memory",
        "pawcare.jwt.secret=test-only-secret-test-only-secret-1234",
        "pawcare.admin.email=admin@test.local",
        "pawcare.admin.password=AdminTest123",
        "pawcare.admin.mobile=09170000001"
})
@Import(AuthFlowTest.TestStore.class)
class AuthFlowTest {

    @TestConfiguration
    static class TestStore {
        @Bean
        UserRepository userRepository() {
            return new UserRepository() {
                private final Map<String, User> byId = new LinkedHashMap<>();

                public synchronized boolean createIfEmailAbsent(User user) {
                    if (findByEmail(user.email()).isPresent()) {
                        return false;
                    }
                    byId.put(user.userId(), user);
                    return true;
                }

                public synchronized Optional<User> findById(String id) {
                    return Optional.ofNullable(byId.get(id));
                }

                public synchronized Optional<User> findByEmail(String email) {
                    return byId.values().stream().filter(u -> u.email().equals(email)).findFirst();
                }

                public synchronized List<User> findAll() {
                    return new ArrayList<>(byId.values());
                }

                public synchronized Optional<User> update(String id, UnaryOperator<User> change) {
                    Optional<User> updated = findById(id).map(change);
                    updated.ifPresent(u -> byId.put(id, u));
                    return updated;
                }
            };
        }
    }

    @Value("${local.server.port}")
    int port;

    @Autowired
    UserRepository users;

    private final HttpClient client = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String json, String cookie,
                                      boolean csrfHeader) throws IOException, InterruptedException {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, json == null ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(json));
        if (json != null) {
            request.header("Content-Type", "application/json");
        }
        if (cookie != null) {
            request.header("Cookie", cookie);
        }
        if (csrfHeader) {
            request.header("X-Requested-With", "PawCare");
        }
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> call(String method, String path, String json, String cookie)
            throws IOException, InterruptedException {
        return send(method, path, json, cookie, true);
    }

    private static String registration(String email) {
        return """
                {"fullName":"Test Owner","email":"%s","mobileNumber":"09171234567",
                 "password":"OwnerTest123","privacyConsent":true,"role":"ADMIN"}""".formatted(email);
    }

    private static String credentials(String email, String password) {
        return "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password);
    }

    private String login(String email, String password) throws IOException, InterruptedException {
        HttpResponse<String> response = call("POST", "/api/auth/login", credentials(email, password), null);
        assertEquals(200, response.statusCode(), response.body());
        String header = response.headers().firstValue("set-cookie").orElseThrow();
        assertTrue(header.contains("HttpOnly"));
        assertTrue(header.contains("SameSite=Strict"));
        return header.substring(0, header.indexOf(';'));
    }

    private static String newEmail() {
        return "u" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
    }

    @Test
    void registrationCreatesOwnerWithHashedPasswordAndBlocksDuplicates() throws Exception {
        String email = newEmail();
        HttpResponse<String> first = call("POST", "/api/auth/register", registration(email), null);
        assertEquals(201, first.statusCode(), first.body());
        assertFalse(first.body().contains("passwordHash"));

        User saved = users.findByEmail(email).orElseThrow();
        assertEquals("OWNER", saved.role().name());
        assertNotEquals("OwnerTest123", saved.passwordHash());
        assertTrue(saved.passwordHash().startsWith("$2"));

        HttpResponse<String> again = call("POST", "/api/auth/register",
                registration(email.toUpperCase()), null);
        assertEquals(409, again.statusCode(), again.body());
    }

    @Test
    void registrationRejectsInvalidFields() throws Exception {
        HttpResponse<String> response = call("POST", "/api/auth/register",
                "{\"fullName\":\"\",\"email\":\"bad\",\"mobileNumber\":\"123\","
                        + "\"password\":\"short\",\"privacyConsent\":false}", null);
        assertEquals(400, response.statusCode());
        for (String field : List.of("fullName", "email", "mobileNumber", "privacyConsent")) {
            assertTrue(response.body().contains(field), field);
        }
    }

    @Test
    void rolesAreEnforced() throws Exception {
        String email = newEmail();
        call("POST", "/api/auth/register", registration(email), null);
        String owner = login(email, "OwnerTest123");
        String admin = login("admin@test.local", "AdminTest123");

        for (String path : List.of("/api/auth/me", "/api/owner/dashboard",
                "/api/vet/dashboard", "/api/admin/dashboard", "/api/admin/users")) {
            assertEquals(401, call("GET", path, null, null).statusCode(), path);
        }
        assertEquals(200, call("GET", "/api/owner/dashboard", null, owner).statusCode());
        assertEquals(403, call("GET", "/api/vet/dashboard", null, owner).statusCode());
        assertEquals(403, call("GET", "/api/admin/users", null, owner).statusCode());
        assertEquals(200, call("GET", "/api/admin/users", null, admin).statusCode());
        assertEquals(403, call("GET", "/api/owner/dashboard", null, admin).statusCode());

        HttpResponse<String> vet = call("POST", "/api/admin/users",
                "{\"fullName\":\"Test Vet\",\"email\":\"vet@test.local\",\"mobileNumber\":\"09170000002\","
                        + "\"password\":\"VetTest1234\",\"role\":\"VET\"}", admin);
        assertEquals(201, vet.statusCode(), vet.body());
        String vetCookie = login("vet@test.local", "VetTest1234");
        assertEquals(200, call("GET", "/api/vet/dashboard", null, vetCookie).statusCode());
        assertEquals(403, call("GET", "/api/admin/users", null, vetCookie).statusCode());
    }

    @Test
    void logoutEndsTheSessionOnTheServer() throws Exception {
        String email = newEmail();
        call("POST", "/api/auth/register", registration(email), null);
        String cookie = login(email, "OwnerTest123");
        assertEquals(200, call("GET", "/api/auth/me", null, cookie).statusCode());
        assertEquals(204, call("POST", "/api/auth/logout", null, cookie).statusCode());
        assertEquals(401, call("GET", "/api/auth/me", null, cookie).statusCode());
    }

    @Test
    void deactivationEndsSessionAndBlocksLogin() throws Exception {
        String email = newEmail();
        HttpResponse<String> created = call("POST", "/api/auth/register", registration(email), null);
        Matcher id = Pattern.compile("\"userId\":\"([^\"]+)\"").matcher(created.body());
        assertTrue(id.find());
        String owner = login(email, "OwnerTest123");
        String admin = login("admin@test.local", "AdminTest123");

        HttpResponse<String> update = call("PUT", "/api/admin/users/" + id.group(1),
                "{\"fullName\":\"Test Owner\",\"mobileNumber\":\"09171234567\","
                        + "\"role\":\"OWNER\",\"status\":\"INACTIVE\"}", admin);
        assertEquals(200, update.statusCode(), update.body());
        assertEquals(401, call("GET", "/api/auth/me", null, owner).statusCode());
        assertEquals(403, call("POST", "/api/auth/login",
                credentials(email, "OwnerTest123"), null).statusCode());
    }

    @Test
    void profileUpdateAndPasswordChange() throws Exception {
        String email = newEmail();
        call("POST", "/api/auth/register", registration(email), null);
        String cookie = login(email, "OwnerTest123");

        HttpResponse<String> profile = call("PUT", "/api/profile",
                "{\"fullName\":\"New Name\",\"mobileNumber\":\"+639181234567\"}", cookie);
        assertEquals(200, profile.statusCode(), profile.body());
        assertTrue(profile.body().contains("09181234567"));

        HttpResponse<String> changed = call("PUT", "/api/profile/password",
                "{\"currentPassword\":\"OwnerTest123\",\"newPassword\":\"Changed1234\"}", cookie);
        assertEquals(200, changed.statusCode(), changed.body());
        assertEquals(401, call("GET", "/api/auth/me", null, cookie).statusCode());
        login(email, "Changed1234");
    }

    @Test
    void fiveFailuresLockTheAccount() throws Exception {
        String email = newEmail();
        call("POST", "/api/auth/register", registration(email), null);
        for (int i = 0; i < 5; i++) {
            HttpResponse<String> bad = call("POST", "/api/auth/login",
                    credentials(email, "Wrong12345"), null);
            assertEquals(401, bad.statusCode());
            assertTrue(bad.body().contains("Invalid email or password."));
        }
        assertEquals(429, call("POST", "/api/auth/login",
                credentials(email, "OwnerTest123"), null).statusCode());
    }

    @Test
    void stateChangesWithoutTheCustomHeaderAreBlocked() throws Exception {
        assertEquals(403, send("POST", "/api/auth/register",
                registration(newEmail()), null, false).statusCode());
    }
}
