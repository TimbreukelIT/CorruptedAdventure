package nl.timtoys.corruptedadventure.temple.unbound;

/**
 * The plan of The Chained Pit (De Geketende Put), the temple of The Unbound Warden, as pure geometry. All positions are
 * relative to the arena origin: the middle of the centre platform, with y = 0 the first air block above its floor. The
 * gate lies to the south (+z).
 *
 * <p>The temple generator and the fight use the same {@link #partAt} to tell the pieces of the arena apart, so what
 * breaks away in a phase is exactly what was built as that piece.
 */
public final class ChainedPitLayout {
    public static final double PIT_RADIUS = 30.5;
    /** Outer edge of the walkway around the pit. */
    public static final double RIM_RADIUS = 36.0;
    /** The first air block above the walkway, the courtyard and the gate. */
    public static final int RIM_Y = 4;

    public static final double CENTRE_RADIUS = 7.4;
    public static final int SOCKET_DISTANCE = 18;
    public static final double SOCKET_RADIUS = 4.4;
    /** x and z of the four small platforms between the socket platforms. */
    public static final int BETWEEN_OFFSET = 13;
    public static final double BETWEEN_RADIUS = 2.5;
    private static final double BRIDGE_WALK = 1.5;
    private static final double BRIDGE_RAIL = 2.5;

    /** The socket platforms: north, east, south, west. */
    public static final int[][] SOCKETS = {{0, -SOCKET_DISTANCE}, {SOCKET_DISTANCE, 0}, {0, SOCKET_DISTANCE}, {-SOCKET_DISTANCE, 0}};
    /** The platforms in between: north-east, south-east, south-west, north-west; k lies between socket k and k + 1. */
    public static final int[][] BETWEEN = {{BETWEEN_OFFSET, -BETWEEN_OFFSET}, {BETWEEN_OFFSET, BETWEEN_OFFSET},
            {-BETWEEN_OFFSET, BETWEEN_OFFSET}, {-BETWEEN_OFFSET, -BETWEEN_OFFSET}};

    /** The drawbridge runs from the south socket platform to the gate. */
    public static final int DRAWBRIDGE_FROM_Z = SOCKET_DISTANCE + 5;
    public static final int GATE_Z = 31;
    public static final int GATE_HALF_WIDTH = 2;
    public static final int GATE_HEIGHT = 6;
    public static final int COURTYARD_FROM_Z = 37;
    public static final int COURTYARD_TO_Z = 49;
    public static final int COURTYARD_HALF_WIDTH = 8;
    /** Where the thrown-out and the dead are set down. */
    public static final int EXIT_Z = 43;

    /** Lowest block of the rock under a platform, and of the loose chains that hang below it. */
    public static final int ROCK_BOTTOM = -6;
    public static final int PLATFORM_BOTTOM = -12;

    public enum Part {
        NONE, CENTRE, SOCKET_NORTH, SOCKET_EAST, SOCKET_SOUTH, SOCKET_WEST,
        BETWEEN_NORTH_EAST, BETWEEN_SOUTH_EAST, BETWEEN_SOUTH_WEST, BETWEEN_NORTH_WEST, DRAWBRIDGE;

        public static Part socket(int index) {
            return values()[SOCKET_NORTH.ordinal() + index];
        }

        public static Part between(int index) {
            return values()[BETWEEN_NORTH_EAST.ordinal() + index];
        }
    }

    /** What a column of a part carries at floor level. */
    public record Column(Part part, boolean rail, boolean bridge, double distance) {
        private static final Column EMPTY = new Column(Part.NONE, false, false, 0);
    }

    private ChainedPitLayout() {
    }

    /** The piece of the arena that stands in this column (the floor, its underside and its rail). */
    public static Column columnAt(int x, int z) {
        double centre = Math.hypot(x, z);
        if (centre <= CENTRE_RADIUS) {
            return new Column(Part.CENTRE, false, false, centre);
        }
        for (int i = 0; i < 4; i++) {
            double d = Math.hypot(x - SOCKETS[i][0], z - SOCKETS[i][1]);
            if (d <= SOCKET_RADIUS) {
                return new Column(Part.socket(i), false, false, d);
            }
        }
        for (int i = 0; i < 4; i++) {
            double d = Math.hypot(x - BETWEEN[i][0], z - BETWEEN[i][1]);
            if (d <= BETWEEN_RADIUS) {
                return new Column(Part.between(i), false, false, d);
            }
        }
        // Bridges: the walk of any bridge wins over the rail of another, so no crossing is walled off.
        Column rail = null;
        for (int i = 0; i < 4; i++) {
            // The spoke from the centre to socket i falls with that socket platform.
            double d = distanceToSegment(x, z, 0, 0, SOCKETS[i][0], SOCKETS[i][1]);
            if (d <= BRIDGE_WALK) {
                return new Column(Part.socket(i), false, true, d);
            }
            if (d <= BRIDGE_RAIL && rail == null) {
                rail = new Column(Part.socket(i), true, true, d);
            }
        }
        for (int i = 0; i < 4; i++) {
            int[] from = SOCKETS[i];
            int[] via = BETWEEN[i];
            int[] to = SOCKETS[(i + 1) % 4];
            double d = Math.min(distanceToSegment(x, z, from[0], from[1], via[0], via[1]),
                    distanceToSegment(x, z, via[0], via[1], to[0], to[1]));
            if (d <= BRIDGE_WALK) {
                return new Column(Part.between(i), false, true, d);
            }
            if (d <= BRIDGE_RAIL && rail == null) {
                rail = new Column(Part.between(i), true, true, d);
            }
        }
        if (Math.abs(x) <= 2 && z >= DRAWBRIDGE_FROM_Z && z < GATE_Z) {
            return new Column(Part.DRAWBRIDGE, Math.abs(x) == 2, true, Math.abs(x));
        }
        return rail != null ? rail : Column.EMPTY;
    }

    /** The first air block above the drawbridge at this z: it climbs from the platform to the gate. */
    public static int drawbridgeHeight(int z) {
        int steps = GATE_Z - DRAWBRIDGE_FROM_Z;
        return Math.min(RIM_Y, Math.max(0, (int) Math.round((z - DRAWBRIDGE_FROM_Z + 1) * (double) RIM_Y / steps)));
    }

    /** The part a block belongs to; NONE for everything that never breaks away. */
    public static Part partAt(int x, int y, int z) {
        if (y < PLATFORM_BOTTOM || y > RIM_Y + 1) {
            return Part.NONE;
        }
        return columnAt(x, z).part();
    }

    /** Whether the position is inside the arena: over the pit, between the mist and the sky of the fight. */
    public static boolean insideArena(double x, double y, double z, int mistDepth, int ceiling) {
        return x * x + z * z <= PIT_RADIUS * PIT_RADIUS && y >= -mistDepth && y <= ceiling;
    }

    private static double distanceToSegment(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax;
        double dz = bz - az;
        double t = Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(px - ax - t * dx, pz - az - t * dz);
    }
}
