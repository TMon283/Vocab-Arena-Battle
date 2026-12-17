package com.vocabarena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.vocabarena.vocabulary.CefrLevel;
import com.vocabarena.vocabulary.VocabularyItem;
import com.vocabarena.vocabulary.jdbc.VocabularyRepository;
import java.net.CookieManager;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;
import tools.jackson.databind.json.JsonMapper;

/** M4.3 / ADR-004 over real HTTP: two signed-in browsers share a private room. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class RoomApiIntegrationTest {

    static final String FIXTURE = "{\"topic\":\"test-fixture\",\"level\":\"A1\",\"direction\":\"EN_TO_VI\"}";

    /** Every message any test socket received, for checks that do not care about order. */
    final List<String> log = new CopyOnWriteArrayList<>();

    @Autowired
    Environment env;
    @Autowired
    VocabularyRepository vocabulary;
    @Autowired
    JsonMapper json;

    class Player {
        final CookieManager cookies = new CookieManager();
        final HttpClient http = HttpClient.newBuilder().cookieHandler(cookies).build();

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
        assertTrue(both.body().contains("\"state\":\"IN_MATCH\""), "both ready starts the match: " + both.body());
        assertEquals(409, host.send("PUT", "/api/v1/rooms/current/config", FIXTURE).statusCode(),
                "the config is frozen during the match");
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

    @Test
    void theLobbyIsPushedOverTheWebSocket() throws Exception {
        Player host = new Player("Chủ");
        Player guest = new Player("Bạn");
        String code = find(host.send("POST", "/api/v1/rooms", FIXTURE).body(), "\"code\":\"([A-Z0-9]{6})\"");
        BlockingQueue<String> events = new LinkedBlockingQueue<>();
        WebSocket socket = openSocket(host, "http://localhost:3000", events);

        String first = events.poll(5, TimeUnit.SECONDS);
        assertTrue(first != null && first.contains("\"eventType\":\"ROOM_UPDATED\"")
                && first.contains("\"version\":1") && first.contains("\"guest\":null"), "state on connect: " + first);

        guest.send("POST", "/api/v1/rooms/join", "{\"code\":\"" + code + "\"}");
        String joined = events.poll(5, TimeUnit.SECONDS);
        assertTrue(joined != null && joined.contains("\"nickname\":\"Bạn\"") && joined.contains("\"you\":\"HOST\""),
                "guest arrival pushed: " + joined);

        host.send("POST", "/api/v1/rooms/current/leave", "{}");
        String left = events.poll(5, TimeUnit.SECONDS);
        assertTrue(left != null && left.contains("\"eventType\":\"ROOM_LEFT\""), "leave pushed: " + left);
        socket.abort();
    }

    @Test
    void aWholeMatchIsPlayedOverTheWebSocket() throws Exception {
        Map<String, List<String>> meanings = vocabulary.findPublished("test-fixture", CefrLevel.A1).stream()
                .collect(Collectors.toMap(VocabularyItem::english, VocabularyItem::vietnameseMeanings));
        Player host = new Player("Chủ");
        Player guest = new Player("Khách");
        String code = find(host.send("POST", "/api/v1/rooms", FIXTURE).body(), "\"code\":\"([A-Z0-9]{6})\"");
        guest.send("POST", "/api/v1/rooms/join", "{\"code\":\"" + code + "\"}");
        BlockingQueue<String> hostEvents = new LinkedBlockingQueue<>();
        BlockingQueue<String> guestEvents = new LinkedBlockingQueue<>();
        WebSocket hostSocket = openSocket(host, "http://localhost:3000", hostEvents);
        WebSocket guestSocket = openSocket(guest, "http://localhost:3000", guestEvents);

        guestSocket.sendText("{\"type\":\"HACK\"}", true).join();
        assertEquals("COMMAND_REJECTED", next(guestEvents, "COMMAND_REJECTED").get("eventType"));

        String catalog = host.get("/api/v1/characters").body();
        assertTrue(catalog.contains("\"code\":\"sora\"") && catalog.contains("\"code\":\"amethyst_swarm\""), catalog);

        host.send("POST", "/api/v1/rooms/current/ready", "{\"ready\":true}");
        guest.send("POST", "/api/v1/rooms/current/ready", "{\"ready\":true}");
        hostSocket.sendText("{\"type\":\"CHARACTER_LOCK\",\"characterId\":\"goku\"}", true).join();
        assertEquals("CHARACTER_REFUSED", payload(next(hostEvents, "COMMAND_REJECTED")).get("reason"), "roster only");
        hostSocket.sendText("{\"type\":\"CHARACTER_LOCK\",\"characterId\":\"akira\"}", true).join();
        guestSocket.sendText("{\"type\":\"CHARACTER_LOCK\",\"characterId\":\"yuna\"}", true).join();
        for (int n = 1; n <= 15; n++) {
            answerCorrectly(hostSocket, hostEvents, meanings, n);
            answerCorrectly(guestSocket, guestEvents, meanings, n);
        }

        Map<String, Object> hostResult = payload(next(hostEvents, "BATTLE_RESULT"));
        Map<String, Object> guestResult = payload(next(guestEvents, "BATTLE_RESULT"));
        assertEquals(java.util.Set.of(hostResult.get("outcome"), guestResult.get("outcome")),
                java.util.Set.of("WIN", "LOSE"), "15-15: the faster player wins (GDD §6.3)");
        assertEquals(List.of(), hostResult.get("review"), "nothing to review after 15 correct answers");
        assertTrue(log.stream().anyMatch(e -> e.contains("\"skillId\":\"glacial_storm\"")
                && e.contains("\"vfxKey\":\"glacial_storm\"")), "Akira's Ultimate with whitelisted keys");
        assertTrue(log.stream().anyMatch(e -> e.contains("\"skillId\":\"frost_needle\"")), "Yuna's Basic");
        hostSocket.abort();
        guestSocket.abort();
    }

    /** Waits for QUESTION_STARTED n, checks it holds no answer key, and answers it over the socket. */
    private void answerCorrectly(WebSocket socket, BlockingQueue<String> events, Map<String, List<String>> meanings,
                                 int n) throws Exception {
        Map<String, Object> event = next(events, "QUESTION_STARTED");
        assertFalse(json.writeValueAsString(event).contains("correct"), "no answer key: " + event);
        Map<String, Object> question = payload(event);
        assertEquals(n, question.get("number"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> options = (List<Map<String, Object>>) question.get("options");
        Object optionId = options.stream()
                .filter(o -> meanings.get((String) question.get("prompt")).contains((String) o.get("text")))
                .findFirst().orElseThrow().get("id");
        socket.sendText("{\"type\":\"BATTLE_ANSWER_SUBMIT\",\"requestId\":\"" + UUID.randomUUID()
                + "\",\"questionNumber\":" + n + ",\"optionId\":\"" + optionId + "\"}", true).join();
    }

    /** The next event of this type; other events in between are skipped. */
    @SuppressWarnings("unchecked")
    private Map<String, Object> next(BlockingQueue<String> events, String type) throws Exception {
        while (true) {
            String text = events.poll(20, TimeUnit.SECONDS);
            assertTrue(text != null, "no " + type + " within 20 s");
            Map<String, Object> event = json.readValue(text, Map.class);
            if (type.equals(event.get("eventType"))) {
                return event;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> payload(Map<String, Object> event) {
        return (Map<String, Object>) event.get("payload");
    }

    @Test
    void theWebSocketRefusesStrangersAndOtherSites() throws Exception {
        Player p = new Player("Lạ");
        assertThrows(CompletionException.class,
                () -> openSocket(p, "https://evil.example", new LinkedBlockingQueue<>()), "foreign origin");
        assertThrows(CompletionException.class, () -> HttpClient.newHttpClient().newWebSocketBuilder()
                .header("Origin", "http://localhost:3000").buildAsync(wsUri(), new WebSocket.Listener() {
                }).join(), "not signed in");
    }

    private WebSocket openSocket(Player player, String origin, BlockingQueue<String> events) {
        String cookie = player.cookies.getCookieStore().getCookies().stream()
                .map(c -> c.getName() + "=" + c.getValue()).collect(Collectors.joining("; "));
        return HttpClient.newHttpClient().newWebSocketBuilder().header("Origin", origin).header("Cookie", cookie)
                .buildAsync(wsUri(), new WebSocket.Listener() {
                    final StringBuilder text = new StringBuilder();

                    @Override
                    public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                        text.append(data);
                        if (last) {
                            events.add(text.toString());
                            log.add(text.toString());
                            text.setLength(0);
                        }
                        ws.request(1);
                        return null;
                    }
                }).join();
    }

    private URI wsUri() {
        return URI.create("ws://localhost:" + env.getProperty("local.server.port") + "/ws");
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
