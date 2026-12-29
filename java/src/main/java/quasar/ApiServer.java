package quasar;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The REST API, on top of the HTTP server included in the JDK. */
final class ApiServer implements AutoCloseable {
    private static final System.Logger LOG = System.getLogger(ApiServer.class.getName());
    private static final int MAX_BODY_BYTES = 100 * 1024;
    private static final String SPLIT_PATH = "/topsecret_split/";

    private final ObjectMapper json =
            new ObjectMapper().enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS);
    /** Latest reading per satellite. Requests run concurrently. */
    private final Map<Satellite, Reading> readings = new ConcurrentHashMap<>();
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private final HttpServer server;

    ApiServer(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.setExecutor(executor);
        server.createContext("/", this::handle);
    }

    void start() {
        server.start();
    }

    int port() {
        return server.getAddress().getPort();
    }

    @Override
    public void close() {
        server.stop(0);
        executor.close();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            int status = 200;
            Object body;
            try {
                body = route(exchange);
            } catch (UndeterminedException e) {
                status = 404;
                body = error(e.getMessage());
            } catch (RequestException e) {
                status = e.status();
                body = error(e.getMessage());
            } catch (RuntimeException e) {
                LOG.log(System.Logger.Level.ERROR, "Unexpected error", e);
                status = 500;
                body = error("internal error");
            }
            byte[] bytes = json.writeValueAsBytes(body);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
        }
    }

    private Object route(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        if (path.equals("/topsecret") || path.equals("/topsecret/")) {
            requireMethod(exchange, "POST");
            return Decoder.decode(Payloads.readings(readBody(exchange)));
        }
        if (path.equals("/topsecret_split") || path.equals(SPLIT_PATH)) {
            requireMethod(exchange, "GET");
            // A copy, so that a concurrent POST cannot change it halfway through.
            return Decoder.decode(Map.copyOf(readings));
        }
        if (path.startsWith(SPLIT_PATH)) {
            requireMethod(exchange, "POST");
            String name = path.substring(SPLIT_PATH.length());
            Satellite satellite = Satellite.find(name)
                    .orElseThrow(() -> new RequestException(404, "unknown satellite: " + name));
            readings.put(satellite, Payloads.reading(readBody(exchange)));
            return Map.of("status", "reading from " + satellite.id() + " stored");
        }
        throw new RequestException(404, "not found");
    }

    private static void requireMethod(HttpExchange exchange, String method) {
        if (!exchange.getRequestMethod().equals(method)) {
            exchange.getResponseHeaders().set("Allow", method);
            throw new RequestException(405, "method not allowed");
        }
    }

    private JsonNode readBody(HttpExchange exchange) throws IOException {
        byte[] bytes = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (bytes.length > MAX_BODY_BYTES) {
            throw new RequestException(413, "body too large");
        }
        try {
            return json.readTree(bytes);
        } catch (JsonProcessingException e) {
            throw new RequestException(400, "the body is not valid JSON");
        }
    }

    private static Map<String, String> error(String message) {
        return Map.of("error", message);
    }
}
