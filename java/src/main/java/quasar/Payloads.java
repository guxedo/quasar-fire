package quasar;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Validates request bodies and turns them into readings. */
final class Payloads {
    private Payloads() {}

    static Map<Satellite, Reading> readings(JsonNode body) {
        JsonNode satellites = body.path("satellites");
        require(satellites.isArray(), "satellites must be an array");
        Map<Satellite, Reading> readings = new EnumMap<>(Satellite.class);
        for (JsonNode node : satellites) {
            JsonNode name = node.path("name");
            require(name.isTextual(), "name must be a string");
            Satellite satellite = Satellite.find(name.textValue())
                    .orElseThrow(() -> new RequestException(400, "unknown satellite: " + name.textValue()));
            Reading previous = readings.put(satellite, reading(node));
            require(previous == null, "duplicated satellite: " + name.textValue());
        }
        return readings;
    }

    static Reading reading(JsonNode node) {
        JsonNode distance = node.path("distance");
        require(
                distance.isNumber() && Double.isFinite(distance.doubleValue()) && distance.doubleValue() >= 0,
                "distance must be a non-negative number");
        JsonNode message = node.path("message");
        require(message.isArray(), "message must be an array of strings");
        List<String> words = new ArrayList<>();
        for (JsonNode word : message) {
            require(word.isTextual(), "message must be an array of strings");
            words.add(word.textValue());
        }
        return new Reading(distance.doubleValue(), words);
    }

    private static void require(boolean condition, String error) {
        if (!condition) {
            throw new RequestException(400, error);
        }
    }
}
