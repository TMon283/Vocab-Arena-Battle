package com.vocabarena;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.env.Environment;

/** M3.7: solo practice over real HTTP + PostgreSQL. Contract: docs/api/PRACTICE_API.md. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(TestcontainersConfiguration.class)
class PracticeApiIntegrationTest {

    private final HttpClient http = HttpClient.newHttpClient();

    @Autowired
    Environment env;

    @Test
    void optionsListOnlyGroupsWithEnoughPublishedWords() throws Exception {
        HttpResponse<String> res = get("/api/v1/practice/options");

        assertEquals(200, res.statusCode());
        assertTrue(res.body().contains("\"test-fixture\""), res.body());
        assertTrue(res.body().contains("\"food\""), res.body());
        assertFalse(res.body().contains("\"B1\""), "animals B1 is DRAFT: " + res.body());
    }

    @Test
    void startingASessionSendsTenQuestionsButNeverTheAnswerKey() throws Exception {
        HttpResponse<String> res = post("/api/v1/practice/sessions",
                "{\"topic\":\"test-fixture\",\"level\":\"A1\",\"direction\":\"EN_TO_VI\"}");

        assertEquals(201, res.statusCode(), res.body());
        assertTrue(res.body().contains("\"sessionId\""), res.body());
        assertTrue(res.body().contains("\"number\":10"), res.body());
        assertFalse(res.body().contains("\"number\":11"), res.body());
        assertFalse(res.body().toLowerCase().contains("correct"), "answer key leaked: " + res.body());
    }

    @Test
    void answeringRevealsTheCorrectOptionAndRepeatingReturnsTheSameResult() throws Exception {
        String session = post("/api/v1/practice/sessions",
                "{\"topic\":\"test-fixture\",\"level\":\"A1\",\"direction\":\"VI_TO_EN\"}").body();
        String id = find(session, "\"sessionId\":\"([^\"]+)\"");
        String option = find(session, "\"id\":\"(q1-o\\d)\"");
        String body = "{\"questionNumber\":1,\"optionId\":\"" + option + "\"}";

        HttpResponse<String> first = post("/api/v1/practice/sessions/" + id + "/answers", body);
        HttpResponse<String> again = post("/api/v1/practice/sessions/" + id + "/answers", body);

        assertEquals(200, first.statusCode(), first.body());
        assertTrue(first.body().contains("\"correctOptionId\":\"q1-o"), first.body());
        assertEquals(first.body(), again.body());
    }

    @Test
    void badRequestsGetClearErrors() throws Exception {
        assertEquals(404, post("/api/v1/practice/sessions/no-such-session/answers",
                "{\"questionNumber\":1,\"optionId\":\"q1-o1\"}").statusCode());
        assertEquals(400, post("/api/v1/practice/sessions",
                "{\"topic\":\"test-fixture\",\"level\":\"A1\"}").statusCode());
        assertEquals(400, post("/api/v1/practice/sessions",
                "{\"topic\":\"animals\",\"level\":\"A2\",\"direction\":\"EN_TO_VI\"}").statusCode(),
                "draft group cannot produce a quiz");
    }

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(path)).GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        return http.send(HttpRequest.newBuilder(uri(path)).header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json)).build(), HttpResponse.BodyHandlers.ofString());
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
