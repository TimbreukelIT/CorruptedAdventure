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
    /**
     * Radius of the fighting arena (63 across): the outer edge of the socket platforms. Every size and position of the
     * arena, the gate and the temple follows from it.
     */
    public static final double ARENA_RADIUS = 31.5;
    /** The pit's edge where it is closest to the middle; it breaks out further than this almost everywhere. */
    public static final double PIT_RADIUS = ARENA_RADIUS + 9.0;
    /** How much further out the jagged edge may break. */
    public static final double EDGE_RAGGED = 7.0;
    /** The furthest the cracks run into the land, from the middle. */
    public static final double FISSURE_REACH = PIT_RADIUS + 34.0;
    /** The first air block above the land at the edge, the courtyard and the gate. */
    public static final int RIM_Y = 4;

    public static final double CENTRE_RADIUS = ARENA_RADIUS * 0.33;
    public static final double SOCKET_RADIUS = ARENA_RADIUS * 0.196;
    public static final int SOCKET_DISTANCE = (int) Math.round(ARENA_RADIUS - SOCKET_RADIUS);
    /** x and z of the four small platforms between the socket platforms. */
    public static final int BETWEEN_OFFSET = (int) Math.round(SOCKET_DISTANCE * 0.72);
    public static final double BETWEEN_RADIUS = ARENA_RADIUS * 0.11;
    private static final double BRIDGE_WALK = 2.0;
    private static final double BRIDGE_RAIL = 3.0;

    /** The socket platforms: north, east, south, west. */
    public static final int[][] SOCKETS = {{0, -SOCKET_DISTANCE}, {SOCKET_DISTANCE, 0}, {0, SOCKET_DISTANCE}, {-SOCKET_DISTANCE, 0}};
    /** The platforms in between: north-east, south-east, south-west, north-west; k lies between socket k and k + 1. */
    public static final int[][] BETWEEN = {{BETWEEN_OFFSET, -BETWEEN_OFFSET}, {BETWEEN_OFFSET, BETWEEN_OFFSET},
            {-BETWEEN_OFFSET, BETWEEN_OFFSET}, {-BETWEEN_OFFSET, -BETWEEN_OFFSET}};

    /** The drawbridge runs from the south socket platform to the gate. */
    public static final int DRAWBRIDGE_FROM_Z = SOCKET_DISTANCE + (int) SOCKET_RADIUS;
    public static final int GATE_Z = (int) Math.ceil(PIT_RADIUS) + 1;
    public static final int GATE_HALF_WIDTH = 2;
    public static final int GATE_HEIGHT = 7;
    public static final int COURTYARD_FROM_Z = GATE_Z + 6;
    public static final int COURTYARD_TO_Z = COURTYARD_FROM_Z + 14;
    public static final int COURTYARD_HALF_WIDTH = 9;
    /** Where the thrown-out and the dead are set down. */
    public static final int EXIT_Z = COURTYARD_FROM_Z + 7;

    /** Lowest block of the rock under a platform, and of the loose chains and roots that hang below it. */
    public static final int ROCK_BOTTOM = -8;
    public static final int PLATFORM_BOTTOM = -14;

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

    /**
     * How far from the middle the pit reaches in the direction of this column: a jagged break, never inside
     * {@link #PIT_RADIUS}, and straight where the gate house stands.
     */
    public static double pitEdge(double x, double z) {
        double angle = Math.atan2(z, x);
        // Sampled round a circle, so the noise closes on itself.
        double u = Math.cos(angle) * 40.0;
        double v = Math.sin(angle) * 40.0;
        double ragged = noise(u, v, 17.0, 1) * 0.65 + noise(u, v, 6.0, 2) * 0.25 + noise(x, z, 3.0, 3) * 0.1;
        // Big bites out of the land here and there.
        ragged = Math.max(0.0, Math.min(1.0, (ragged - 0.2) * 1.7));
        double gate = z > 0 ? Math.max(0.0, Math.min(1.0, (Math.abs(x) - 11.0) / 8.0)) : 1.0;
        return PIT_RADIUS + EDGE_RAGGED * ragged * gate;
    }

    /** Direction (radians, 0 = +x, a quarter turn = +z) and length beyond {@link #PIT_RADIUS} of every crack. */
    private static final double[][] FISSURES = {{-1.57, 30}, {-0.95, 22}, {-0.30, 34}, {0.42, 26}, {1.02, 18},
            {2.20, 20}, {2.75, 33}, {-2.80, 24}, {-2.15, 29}};

    /**
     * How deep the crack in this column cuts below the surface, 0 for none. The cracks run from the edge out into the
     * land, wandering, narrowing and getting shallower; none towards the gate.
     */
    public static int fissureDepth(int x, int z) {
        double r = Math.hypot(x, z);
        if (r <= PIT_RADIUS || r > FISSURE_REACH) {
            return 0;
        }
        double angle = Math.atan2(z, x);
        for (int i = 0; i < FISSURES.length; i++) {
            double t = (r - PIT_RADIUS) / FISSURES[i][1];
            if (t > 1.0) {
                continue;
            }
            double wander = (noise(r, i * 31.0, 9.0, 4) - 0.5) * 12.0 + (noise(r, i * 31.0, 3.0, 5) - 0.5) * 3.0;
            double off = Math.atan2(Math.sin(angle - FISSURES[i][0]), Math.cos(angle - FISSURES[i][0])) * r - wander;
            double half = 0.6 + 2.4 * (1.0 - t);
            if (Math.abs(off) <= half) {
                return 1 + (int) ((1.0 - t) * 18.0 * (1.0 - 0.5 * Math.abs(off) / half));
            }
        }
        return 0;
    }

    /** Smooth value noise in [0, 1): a pure function of the position, the same in every world. */
    public static double noise(double x, double z, double scale, int salt) {
        double px = x / scale;
        double pz = z / scale;
        int x0 = (int) Math.floor(px);
        int z0 = (int) Math.floor(pz);
        double tx = px - x0;
        double tz = pz - z0;
        tx = tx * tx * (3.0 - 2.0 * tx);
        tz = tz * tz * (3.0 - 2.0 * tz);
        double near = value(x0, z0, salt) * (1.0 - tx) + value(x0 + 1, z0, salt) * tx;
        double far = value(x0, z0 + 1, salt) * (1.0 - tx) + value(x0 + 1, z0 + 1, salt) * tx;
        return near * (1.0 - tz) + far * tz;
    }

    private static double value(int x, int z, int salt) {
        return hash(x, salt, z) % 4096 / 4096.0;
    }

    /** A positional hash: the same temple every time, whatever order the chunks come in. */
    public static int hash(int x, int y, int z) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return (int) ((h ^ (h >>> 16)) & 0x7FFFFFFF);
    }

    private static double distanceToSegment(double px, double pz, double ax, double az, double bx, double bz) {
        double dx = bx - ax;
        double dz = bz - az;
        double t = Math.max(0, Math.min(1, ((px - ax) * dx + (pz - az) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(px - ax - t * dx, pz - az - t * dz);
    }
}
