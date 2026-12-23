package dev.funnynews.fact;

/** Where a fact makes sense. */
public sealed interface Area {

    /** Good for a place and its surroundings. */
    record Circle(double latitude, double longitude, double radiusMeters) implements Area {

        private static final double MAX_RADIUS_METERS = 1_000_000;

        public Circle {
            requireCoordinates(latitude, longitude);
            if (!(radiusMeters > 0 && radiusMeters <= MAX_RADIUS_METERS)) {
                throw new IllegalArgumentException("Radius must be between 0 and " + MAX_RADIUS_METERS + " m");
            }
        }
    }

    /**
     * Good for dividing a region into cells that do not overlap. A point on a shared edge belongs to both cells, so
     * keep the edges off multiples of 0.1 degree, to which clients round the location.
     */
    record Box(double south, double west, double north, double east) implements Area {

        public Box {
            requireCoordinates(south, west);
            requireCoordinates(north, east);
            if (south >= north || west >= east) {
                throw new IllegalArgumentException("Box must have a positive size");
            }
        }
    }

    private static void requireCoordinates(double latitude, double longitude) {
        if (!(latitude >= -90 && latitude <= 90) || !(longitude >= -180 && longitude <= 180)) {
            throw new IllegalArgumentException("Coordinates out of range");
        }
    }
}
