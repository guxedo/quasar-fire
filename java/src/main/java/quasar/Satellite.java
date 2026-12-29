package quasar;

import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;

/** Satellites in service. {@link Location#getLocation} expects distances in this order. */
public enum Satellite {
    KENOBI(-500, -200),
    SKYWALKER(100, -100),
    SATO(500, 100);

    private final Position position;

    Satellite(double x, double y) {
        this.position = new Position(x, y);
    }

    public Position position() {
        return position;
    }

    /** The name used by the API. */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Optional<Satellite> find(String id) {
        return Stream.of(values()).filter(s -> s.name().equalsIgnoreCase(id)).findFirst();
    }
}
