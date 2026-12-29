package quasar;

public record Position(double x, double y) {
    double distanceTo(Position other) {
        return Math.hypot(x - other.x, y - other.y);
    }
}
