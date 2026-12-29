package quasar;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.StreamSupport;
import org.junit.Test;

/** Runs the cases shared by the three implementations (contract/cases.json). */
public class ContractTest {
    private static final ObjectMapper JSON = new ObjectMapper();

    private final HttpClient client = HttpClient.newHttpClient();
    private final JsonNode cases = JSON.readTree(Path.of("..", "contract", "cases.json").toFile());

    public ContractTest() throws IOException {}

    @Test
    public void location() {
        for (JsonNode test : cases.get("location")) {
            String name = test.get("name").textValue();
            double[] distances = StreamSupport.stream(test.get("distances").spliterator(), false)
                    .mapToDouble(JsonNode::doubleValue)
                    .toArray();
            JsonNode expected = test.get("expected");
            if (expected.isNull()) {
                assertThrows(name, UndeterminedException.class, () -> Location.getLocation(distances));
                continue;
            }
            double tolerance = test.path("tolerance").asDouble(0.01);
            Position ship = Location.getLocation(distances);
            assertEquals(name, expected.get("x").doubleValue(), ship.x(), tolerance);
            assertEquals(name, expected.get("y").doubleValue(), ship.y(), tolerance);
        }
    }

    @Test
    public void message() {
        for (JsonNode test : cases.get("message")) {
            String name = test.get("name").textValue();
            @SuppressWarnings("unchecked")
            List<String>[] messages = StreamSupport.stream(test.get("messages").spliterator(), false)
                    .map(words -> JSON.convertValue(words, List.class))
                    .toArray(List[]::new);
            JsonNode expected = test.get("expected");
            if (expected.isNull()) {
                assertThrows(name, UndeterminedException.class, () -> Message.getMessage(messages));
            } else {
                assertEquals(name, expected.textValue(), Message.getMessage(messages));
            }
        }
    }

    @Test
    public void http() throws Exception {
        for (JsonNode test : cases.get("http")) {
            String name = test.get("name").textValue();
            try (ApiServer server = new ApiServer(0)) {
                server.start();
                for (JsonNode step : test.get("steps")) {
                    HttpResponse<String> response = send(
                            server,
                            step.get("method").textValue(),
                            step.get("path").textValue(),
                            step.has("body") ? step.get("body").toString() : "");
                    JsonNode body = JSON.readTree(response.body());
                    assertEquals(name + ": " + body, step.get("status").intValue(), response.statusCode());
                    if (response.statusCode() >= 400) {
                        assertFalse(name, body.path("error").asText().isEmpty());
                    }
                    if (step.has("expected")) {
                        assertResult(name, step.get("expected"), body);
                    }
                }
            }
        }
    }

    @Test
    public void invalidRequests() throws Exception {
        try (ApiServer server = new ApiServer(0)) {
            server.start();
            assertEquals(400, send(server, "POST", "/topsecret/", "{").statusCode());
            assertEquals(400, send(server, "POST", "/topsecret/", "").statusCode());
            assertEquals(413, send(server, "POST", "/topsecret/", " ".repeat(200_000)).statusCode());
            assertEquals(405, send(server, "GET", "/topsecret/", "").statusCode());
            assertEquals(404, send(server, "GET", "/", "").statusCode());
        }
    }

    private HttpResponse<String> send(ApiServer server, String method, String path, String body)
            throws IOException, InterruptedException {
        URI uri = URI.create("http://localhost:" + server.port() + path);
        HttpRequest request = HttpRequest.newBuilder(uri)
                .header("Content-Type", "application/json")
                .method(method, BodyPublishers.ofString(body))
                .build();
        return client.send(request, BodyHandlers.ofString());
    }

    private static void assertResult(String name, JsonNode expected, JsonNode actual) {
        assertEquals(name, expected.get("message"), actual.get("message"));
        for (String axis : List.of("x", "y")) {
            assertEquals(
                    name,
                    expected.get("position").get(axis).doubleValue(),
                    actual.get("position").get(axis).doubleValue(),
                    0);
        }
    }
}
