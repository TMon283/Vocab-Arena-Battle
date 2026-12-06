package com.vocabarena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.identity.Account;
import com.vocabarena.identity.web.AccountService;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

/** M4.1 / ADR-002 over real HTTP, cookies and PostgreSQL. Contract: docs/api/AUTH_API.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class AuthApiIntegrationTest {

    @Autowired
    Environment env;

    @Autowired
    AccountService accounts;

    /** One browser: its own cookie jar, fetches a CSRF token before every write like the frontend does. */
    class Browser {
        final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        HttpResponse<String> get(String path) throws Exception {
            return http.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> send(String method, String path, String json, boolean withCsrf) throws Exception {
            HttpRequest.Builder req = HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                    .method(method, HttpRequest.BodyPublishers.ofString(json));
            if (withCsrf) {
                String csrf = get("/api/v1/auth/csrf").body();
                req.header(find(csrf, "\"headerName\":\"([^\"]+)\""), find(csrf, "\"token\":\"([^\"]+)\""));
            }
            return http.send(req.build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> post(String path, String json) throws Exception {
            return send("POST", path, json, true);
        }
    }

    static String unique() {
        return "u" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
    }

    static String registration(String login, String password) {
        return "{\"loginName\":\"" + login + "\",\"password\":\"" + password
                + "\",\"nickname\":\"Bé Na\",\"avatarKey\":\"avatar-3\"}";
    }

    @Test
    void registeringSignsYouInAndNeverReturnsThePassword() throws Exception {
        Browser b = new Browser();

        HttpResponse<String> reg = b.post("/api/v1/auth/register", registration(unique(), "secret-pass-1"));
        HttpResponse<String> me = b.get("/api/v1/me");

        assertEquals(201, reg.statusCode(), reg.body());
        assertFalse(reg.body().contains("secret-pass-1") || reg.body().toLowerCase().contains("password"), reg.body());
        assertEquals(200, me.statusCode(), me.body());
        assertTrue(me.body().contains("\"nickname\":\"Bé Na\""), me.body());
        assertTrue(me.body().contains("\"provider\":\"LOCAL\""), me.body());
    }

    @Test
    void loginNamesAreUniqueIgnoringCase() throws Exception {
        String login = unique();
        new Browser().post("/api/v1/auth/register", registration(login, "secret-pass-1"));

        HttpResponse<String> again = new Browser().post("/api/v1/auth/register",
                registration(login.toUpperCase(), "secret-pass-2"));

        assertEquals(409, again.statusCode(), again.body());
    }

    @Test
    void loginWorksOnlyWithTheRightPasswordAndGivesTheSameAnswerForUnknownNames() throws Exception {
        String login = unique();
        new Browser().post("/api/v1/auth/register", registration(login, "secret-pass-1"));
        Browser b = new Browser();

        HttpResponse<String> wrong = b.post("/api/v1/auth/login", "{\"loginName\":\"" + login + "\",\"password\":\"nope-nope\"}");
        HttpResponse<String> unknown = b.post("/api/v1/auth/login", "{\"loginName\":\"" + unique() + "\",\"password\":\"nope-nope\"}");
        HttpResponse<String> right = b.post("/api/v1/auth/login", "{\"loginName\":\"" + login + "\",\"password\":\"secret-pass-1\"}");

        assertEquals(401, wrong.statusCode());
        assertEquals(wrong.body(), unknown.body(), "must not reveal whether the login name exists");
        assertEquals(200, right.statusCode(), right.body());
        assertEquals(200, b.get("/api/v1/me").statusCode());
    }

    @Test
    void protectedEndpointsAnswer401WithoutASessionAndAfterLogout() throws Exception {
        Browser b = new Browser();
        assertEquals(401, b.get("/api/v1/me").statusCode());

        b.post("/api/v1/auth/register", registration(unique(), "secret-pass-1"));
        assertEquals(200, b.get("/api/v1/me").statusCode());
        assertEquals(204, b.post("/api/v1/auth/logout", "{}").statusCode());

        assertEquals(401, b.get("/api/v1/me").statusCode());
    }

    @Test
    void writesWithoutACsrfTokenAreRefused() throws Exception {
        HttpResponse<String> res = new Browser().send("POST", "/api/v1/auth/register",
                registration(unique(), "secret-pass-1"), false);

        assertEquals(403, res.statusCode());
    }

    @Test
    void repeatedWrongPasswordsLockTheLoginNameTemporarily() throws Exception {
        String login = unique();
        new Browser().post("/api/v1/auth/register", registration(login, "secret-pass-1"));
        Browser b = new Browser();
        for (int i = 0; i < 5; i++) {
            b.post("/api/v1/auth/login", "{\"loginName\":\"" + login + "\",\"password\":\"bad-guess-" + i + "\"}");
        }

        HttpResponse<String> evenTheRightOne = b.post("/api/v1/auth/login",
                "{\"loginName\":\"" + login + "\",\"password\":\"secret-pass-1\"}");

        assertEquals(429, evenTheRightOne.statusCode());
    }

    @Test
    void invalidRegistrationDataIsRejected() throws Exception {
        Browser b = new Browser();
        assertEquals(400, b.post("/api/v1/auth/register", registration("ab", "secret-pass-1")).statusCode());
        assertEquals(400, b.post("/api/v1/auth/register", registration(unique(), "short")).statusCode());
        assertEquals(400, b.post("/api/v1/auth/register", "{\"loginName\":\"" + unique()
                + "\",\"password\":\"secret-pass-1\",\"nickname\":\"Admin\",\"avatarKey\":\"avatar-3\"}").statusCode());
    }

    @Test
    void googleSignInStoresOnlyTheSubjectAndAsksForAProfileOnce() {
        String sub = "google-" + UUID.randomUUID();

        Account first = accounts.signInWithGoogle(sub);
        Account second = accounts.signInWithGoogle(sub);
        Account named = accounts.updateProfile(first.id(), "Lửa Đỏ", "avatar-1");

        assertEquals(first.id(), second.id());
        assertTrue(first.needsProfile());
        assertEquals("GOOGLE", first.provider());
        assertFalse(named.needsProfile());
        assertNotEquals(null, named.nickname());
    }

    @Test
    void guestPracticeStillWorksWithoutSignInOrCsrf() throws Exception {
        HttpResponse<String> res = new Browser().send("POST", "/api/v1/practice/sessions",
                "{\"topic\":\"test-fixture\",\"level\":\"A1\",\"direction\":\"EN_TO_VI\"}", false);

        assertEquals(201, res.statusCode(), res.body());
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + env.getProperty("local.server.port") + path);
    }

    private static String find(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        assertTrue(m.find(), regex + " not found in " + text);
        return m.group(1);
    }
}
