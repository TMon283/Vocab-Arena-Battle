package com.vocabarena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

/** M4.3 / ADR-004 over real HTTP: two signed-in browsers share a private room. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class RoomApiIntegrationTest {

    static final String FIXTURE = "{\"topic\":\"test-fixture\",\"level\":\"A1\",\"direction\":\"EN_TO_VI\"}";

    @Autowired
    Environment env;

    class Player {
        final HttpClient http = HttpClient.newBuilder().cookieHandler(new CookieManager()).build();

        Player(String nickname) throws Exception {
            String login = "r" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
            HttpResponse<String> res = send("POST", "/api/v1/auth/register", "{\"loginName\":\"" + login
                    + "\",\"password\":\"secret-pass-1\",\"nickname\":\"" + nickname + "\",\"avatarKey\":\"avatar-2\"}");
            assertEquals(201, res.statusCode(), res.body());
        }

        HttpResponse<String> get(String path) throws Exception {
            return http.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        HttpResponse<String> send(String method, String path, String json) throws Exception {
            String csrf = get("/api/v1/auth/csrf").body();
            return http.send(HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                    .header(find(csrf, "\"headerName\":\"([^\"]+)\""), find(csrf, "\"token\":\"([^\"]+)\""))
                    .method(method, HttpRequest.BodyPublishers.ofString(json)).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    void twoPlayersMeetInARoomGetReadyAndOnlyTheHostConfigures() throws Exception {
        Player host = new Player("Chủ Phòng");
        Player guest = new Player("Khách");

        HttpResponse<String> created = host.send("POST", "/api/v1/rooms", FIXTURE);
        assertEquals(201, created.statusCode(), created.body());
        String code = find(created.body(), "\"code\":\"([A-Z0-9]{6})\"");

        HttpResponse<String> joined = guest.send("POST", "/api/v1/rooms/join",
                "{\"code\":\"" + code.toLowerCase() + "\"}");
        assertEquals(200, joined.statusCode(), joined.body());
        assertTrue(joined.body().contains("\"you\":\"GUEST\""), joined.body());
        assertTrue(joined.body().contains("\"nickname\":\"Chủ Phòng\""), joined.body());
        assertFalse(joined.body().matches("(?s).*[0-9a-f]{8}-[0-9a-f]{4}-.*"), "no account ids: " + joined.body());

        assertEquals(403, guest.send("PUT", "/api/v1/rooms/current/config", FIXTURE).statusCode());
        host.send("POST", "/api/v1/rooms/current/ready", "{\"ready\":true}");
        HttpResponse<String> both = guest.send("POST", "/api/v1/rooms/current/ready", "{\"ready\":true}");
        assertTrue(both.body().contains("\"bothReady\":true"), both.body());

        HttpResponse<String> reconfigured = host.send("PUT", "/api/v1/rooms/current/config",
                "{\"topic\":\"test-fixture\",\"level\":\"A1\",\"direction\":\"VI_TO_EN\"}");
        assertTrue(reconfigured.body().contains("\"bothReady\":false"), reconfigured.body());
    }

    @Test
    void aRemovedGuestLosesTheRoomAndCannotRejoin() throws Exception {
        Player host = new Player("Chủ");
        Player guest = new Player("Lạ");
        String code = find(host.send("POST", "/api/v1/rooms", FIXTURE).body(), "\"code\":\"([A-Z0-9]{6})\"");
        guest.send("POST", "/api/v1/rooms/join", "{\"code\":\"" + code + "\"}");

        assertEquals(200, host.send("POST", "/api/v1/rooms/current/remove-guest", "{}").statusCode());

        assertEquals(404, guest.get("/api/v1/rooms/current").statusCode());
        assertEquals(403, guest.send("POST", "/api/v1/rooms/join", "{\"code\":\"" + code + "\"}").statusCode());
    }

    @Test
    void roomsNeedSignInAndAPlayableConfig() throws Exception {
        HttpClient anonymous = HttpClient.newHttpClient();
        assertEquals(401, anonymous.send(HttpRequest.newBuilder(uri("/api/v1/rooms/current")).GET().build(),
                HttpResponse.BodyHandlers.ofString()).statusCode());

        Player p = new Player("Thử");
        assertEquals(400, p.send("POST", "/api/v1/rooms",
                "{\"topic\":\"no-such-topic\",\"level\":\"A1\",\"direction\":\"EN_TO_VI\"}").statusCode(), "unknown group");
        assertEquals(404, p.send("POST", "/api/v1/rooms/join", "{\"code\":\"ZZZZZZ\"}").statusCode());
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
