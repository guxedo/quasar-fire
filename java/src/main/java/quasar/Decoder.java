package quasar;

import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** Combines one reading per satellite into the position and message of the ship. */
final class Decoder {
    record Result(Position position, String message) {}

    private Decoder() {}

    static Result decode(Map<Satellite, Reading> readings) {
        String missing = Stream.of(Satellite.values())
                .filter(satellite -> !readings.containsKey(satellite))
                .map(Satellite::id)
                .collect(Collectors.joining(", "));
        if (!missing.isEmpty()) {
            throw new UndeterminedException("not enough information, missing satellites: " + missing);
        }

        Reading kenobi = readings.get(Satellite.KENOBI);
        Reading skywalker = readings.get(Satellite.SKYWALKER);
        Reading sato = readings.get(Satellite.SATO);
        Position ship = Location.getLocation(kenobi.distance(), skywalker.distance(), sato.distance());
        String message = Message.getMessage(kenobi.message(), skywalker.message(), sato.message());
        return new Result(new Position(round(ship.x()), round(ship.y())), message);
    }

    private static double round(double value) {
        return Math.round(value * 100) / 100.0;
    }
}
