package quasar;

public final class Location {
    /**
     * Largest accepted gap between a received distance and the one implied by the
     * computed position. It absorbs rounding in the readings. See docs/solution.md.
     */
    private static final double TOLERANCE = 2;

    private Location() {}

    /** Returns the position of the emitter, given its distance to each satellite. */
    public static Position getLocation(double... distances) {
        Satellite[] satellites = Satellite.values();
        if (distances.length != satellites.length) {
            throw new UndeterminedException("exactly " + satellites.length + " distances are required");
        }
        for (double distance : distances) {
            if (!Double.isFinite(distance) || distance < 0) {
                throw new UndeterminedException("distances must be finite and non-negative");
            }
        }

        Position s1 = satellites[0].position();
        Position s2 = satellites[1].position();
        Position s3 = satellites[2].position();

        // Subtracting the first circle from the other two leaves a linear system:
        //   a1*x + b1*y = c1
        //   a2*x + b2*y = c2
        double a1 = 2 * (s2.x() - s1.x());
        double b1 = 2 * (s2.y() - s1.y());
        double a2 = 2 * (s3.x() - s1.x());
        double b2 = 2 * (s3.y() - s1.y());
        double c1 = square(distances[0]) - square(distances[1]) + squaredNorm(s2) - squaredNorm(s1);
        double c2 = square(distances[0]) - square(distances[2]) + squaredNorm(s3) - squaredNorm(s1);

        // Never zero: the satellites are not aligned.
        double determinant = a1 * b2 - a2 * b1;
        Position ship = new Position(
                (c1 * b2 - c2 * b1) / determinant,
                (a1 * c2 - a2 * c1) / determinant);

        // The linear system always has a solution, even if the circles never meet.
        for (int i = 0; i < distances.length; i++) {
            double error = Math.abs(ship.distanceTo(satellites[i].position()) - distances[i]);
            if (!(error <= TOLERANCE)) { // written this way so NaN is rejected too
                throw new UndeterminedException("the distances do not meet at a single point");
            }
        }
        return ship;
    }

    private static double square(double value) {
        return value * value;
    }

    private static double squaredNorm(Position p) {
        return square(p.x()) + square(p.y());
    }
}
