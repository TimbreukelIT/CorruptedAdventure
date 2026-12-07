package nl.timtoys.corruptedadventure.temple.sun;

/**
 * The shape of the Sun Warden's temple, carved into a canyon wall, as a pure function of local block coordinates
 * (plate: zegelwachter-grens2-3). Origin: the middle of the arena; y 0 is the first air layer above the arena floor;
 * +z looks out of the facade, down the canyon, toward the volcanoes of ring 3; the temple hall lies at -z.
 *
 * <p>The way in: plateau, two flights down the west wall, the terrace beside the arena, a stair through the rock into
 * the hall, and gate N into the arena. Gate Z leads out into the canyon. The arena is a pit: floor radius 15, three
 * tribune steps to radius 19, rock all round, open sky.
 */
public final class SunTempleShape {
    /** Footprint, inclusive. */
    public static final int MIN_X = -56;
    public static final int MAX_X = 56;
    public static final int MIN_Z = -62;
    public static final int MAX_Z = 80;
    /** Deepest layer the temple sets; below it the world stays. */
    public static final int MIN_Y = -6;
    /** The plateau's standing height above the arena floor. */
    public static final int PLATEAU = 55;
    /** Nothing above this is touched by the plateau; mountains higher still are cut off up to {@link #CLEAR_TOP}. */
    public static final int CLEAR_TOP = 110;

    public static final double FLOOR_RADIUS = 15.4;
    public static final double ARENA_RADIUS = 19.4;
    public static final int TERRACE = 11;
    public static final int PILLAR_HEIGHT = 7;
    public static final int GATE_HALF = 2;
    public static final int GATE_HEIGHT = 7;
    private static final int BLEND = 18;
    private static final int FACADE_Z = -22;
    private static final int FACADE_HALF = 17;
    private static final int FACADE_TOP = 36;

    /** South-west corner (lowest x, lowest z) of the eight 2 x 2 pillars on radius ~11. */
    private static final int[][] PILLARS = {
            {-5, -11}, {4, -11}, {10, -5}, {10, 4}, {4, 10}, {-5, 10}, {-11, 4}, {-11, -5}};
    /** Indices into {@link #pillars()} of the four that fall in phase 2. */
    private static final int[] FALLING = {1, 3, 5, 7};
    /** The four seal pedestals on radius ~6. */
    private static final int[][] SOCKETS = {{-4, -4}, {4, -4}, {4, 4}, {-4, 4}};

    /** The reliefs' inner column and top row; the sun's rays end just before them. */
    private static final int RELIEF_X = 5;
    private static final int RELIEF_TOP = 27;
    private static final String[] RELIEF = {
            "....###....",
            "#...#.#...#",
            "#...###...#",
            "##...#...##",
            ".##.###.##.",
            "..#######..",
            "....###....",
            ".#########.",
            "##..###..##",
            "#..#####..#",
            "#..#.#.#..#",
            "...#.#.#...",
            "...##.##...",
            "...#...#...",
            "..##...##..",
    };

    public enum Cell {
        /** Leave the world as it is. */
        KEEP,
        AIR,
        /** Banded canyon rock; the layer depends on the world height. */
        STRATA,
        /** The sandy top of the plateau and the canyon bed. */
        SAND_TOP,
        FLOOR,
        FLOOR_STRIPE,
        FLOOR_MARK,
        BRICKS,
        CUT,
        SMOOTH,
        CHISELED,
        SUN,
        DEW,
        PILLAR,
        LAMP,
        /** Stairs; the suffix is the side the step rises to. */
        STAIR_EAST,
        STAIR_WEST,
        STAIR_NORTH,
        STAIR_SOUTH
    }

    private SunTempleShape() {
    }

    public static int[][] pillars() {
        return PILLARS;
    }

    public static int[] fallingPillars() {
        return FALLING;
    }

    public static int[][] sockets() {
        return SOCKETS;
    }

    public static boolean inFootprint(int x, int z) {
        return x >= MIN_X && x <= MAX_X && z >= MIN_Z && z <= MAX_Z;
    }

    /** Distance from the middle of the arena to the middle of block column (x, z). */
    public static double radius(int x, int z) {
        return Math.sqrt((double) x * x + (double) z * z);
    }

    /** Whether (x, z) is a column of the open arena floor inside the tribune. */
    public static boolean isFloor(int x, int z) {
        return radius(x, z) <= FLOOR_RADIUS;
    }

    public static boolean isPillar(int x, int z) {
        return pillarAt(x, z) >= 0;
    }

    public static int pillarAt(int x, int z) {
        for (int i = 0; i < PILLARS.length; i++) {
            int dx = x - PILLARS[i][0];
            int dz = z - PILLARS[i][1];
            if (dx >= 0 && dx < 2 && dz >= 0 && dz < 2) {
                return i;
            }
        }
        return -1;
    }

    /**
     * The block at local (x, y, z).
     *
     * @param natural the standing height of the untouched terrain in this column, relative to the arena floor
     */
    public static Cell at(int x, int y, int z, int natural) {
        if (!inFootprint(x, z) || y < MIN_Y || y > CLEAR_TOP) {
            return Cell.KEEP;
        }
        double r = radius(x, z);
        if (r <= ARENA_RADIUS) {
            return arena(x, y, z, r);
        }
        Cell cell = gates(x, y, z);
        if (cell == null) {
            cell = hall(x, y, z);
        }
        if (cell == null) {
            cell = sideStair(x, y, z);
        }
        if (cell == null) {
            cell = wallStairs(x, y, z);
        }
        if (cell == null) {
            cell = facade(x, y, z);
        }
        if (cell == null) {
            cell = canyon(x, y, z, natural);
        }
        if (cell == null) {
            cell = rock(x, y, z, natural);
        }
        return cell;
    }

    private static Cell arena(int x, int y, int z, double r) {
        boolean gateLane = Math.abs(x) <= GATE_HALF && Math.abs(z) > 12;
        int step = gateLane || r <= FLOOR_RADIUS ? 0 : r <= 16.7 ? 1 : r <= 18.0 ? 2 : 3;
        if (y >= step) {
            if (step == 0 && isPillar(x, z) && y < PILLAR_HEIGHT) {
                return y == PILLAR_HEIGHT - 1 || y == 0 ? Cell.CHISELED : Cell.PILLAR;
            }
            return Cell.AIR;
        }
        if (step > 0) {
            return y == step - 1 ? (r > 18.0 ? Cell.CHISELED : Cell.CUT) : Cell.BRICKS;
        }
        if (y == -1) {
            return floorPattern(x, z, r);
        }
        return Cell.BRICKS;
    }

    private static Cell floorPattern(int x, int z, double r) {
        if (Math.abs(x) <= 2 && Math.abs(z) <= 2) {
            return Math.abs(x) == 2 || Math.abs(z) == 2 ? Cell.CHISELED : x == 0 && z == 0 ? Cell.SUN : Cell.CUT;
        }
        // The hourglass between the statue and the sides, the rings, and the north-south stripes of the plate.
        if (Math.abs(z) <= Math.abs(x) / 3 && Math.abs(x) <= 11) {
            return Cell.FLOOR_MARK;
        }
        if (r > 13.6 || (r > 5.5 && r <= 6.6)) {
            return Cell.FLOOR_MARK;
        }
        return Math.floorMod(x + 1, 4) < 2 ? Cell.FLOOR_STRIPE : Cell.FLOOR;
    }

    private static Cell gates(int x, int y, int z) {
        if (Math.abs(x) > GATE_HALF + 1 || z < FACADE_Z || z > 28) {
            return null;
        }
        boolean frame = Math.abs(x) == GATE_HALF + 1;
        if (frame) {
            return y >= 0 && y <= GATE_HEIGHT && (z <= -19 || z <= 23) ? Cell.CHISELED : null;
        }
        if (y >= 0 && y < GATE_HEIGHT) {
            return Cell.AIR;
        }
        if (y == GATE_HEIGHT && z <= 23) {
            return Cell.CHISELED;
        }
        return y == -1 ? Cell.FLOOR_MARK : null;
    }

    private static Cell hall(int x, int y, int z) {
        if (Math.abs(x) > 9 || z < -41 || z > FACADE_Z - 1) {
            return null;
        }
        if (Math.abs(x) == 9 || z == -41) {
            if (y < -1 || y > 12) {
                return null;
            }
            if (Math.abs(x) == 9 && x < 0 && z >= -33 && z <= -31 && y >= 0 && y <= 3) {
                return null; // the side stair breaks through here
            }
            return y == 0 || y == 11 ? Cell.CHISELED : y == 6 && Math.floorMod(x + z, 6) == 0 ? Cell.LAMP : Cell.BRICKS;
        }
        if (y == -1) {
            return Math.abs(x) <= 2 ? Cell.FLOOR_MARK : Cell.SMOOTH;
        }
        if (y == 12) {
            return Math.floorMod(z, 5) == 0 ? Cell.CHISELED : Cell.CUT;
        }
        if (y < 0 || y > 12) {
            return null;
        }
        // Two rows of columns with a lamp in their capitals.
        if (Math.abs(x) == 5 && Math.floorMod(z + 25, 6) == 0) {
            return y == 8 ? Cell.LAMP : y == 0 || y == 11 ? Cell.CHISELED : Cell.PILLAR;
        }
        // The old offering table against the back wall.
        if (Math.abs(x) <= 2 && z == -40) {
            return y == 0 ? Cell.CHISELED : y == 1 && x == 0 ? Cell.DEW : Cell.AIR;
        }
        return Cell.AIR;
    }

    /** The stair through the rock from the terrace down into the hall: x -20..-10, three wide. */
    private static Cell sideStair(int x, int y, int z) {
        if (x < -20 || x > -9 || z < -34 || z > -30) {
            return null;
        }
        int step = Math.min(TERRACE, -9 - x);
        if (z == -34 || z == -30) {
            return y >= step - 1 && y <= step + 4 && x > -20 ? Cell.BRICKS : null;
        }
        if (y == step - 1) {
            return step == 0 ? Cell.SMOOTH : Cell.STAIR_WEST;
        }
        if (y >= step && y < step + 4) {
            return x == -14 && z == -33 && y == step + 3 ? Cell.LAMP : Cell.AIR;
        }
        if (y == step + 4 && x > -20) {
            return Cell.CUT;
        }
        return y >= 0 && y < step - 1 ? Cell.STRATA : null;
    }

    /**
     * The two flights cut into the west cliff: the first rises southward from the terrace (x -31..-28), a landing, the
     * second rises northward to the plateau (x -35..-32).
     */
    private static Cell wallStairs(int x, int y, int z) {
        int standing;
        Cell stair;
        if (x >= -31 && x <= -28 && z >= -14 && z <= 10) {
            standing = TERRACE + Math.max(0, z + 11);
            stair = Cell.STAIR_SOUTH;
        } else if (x >= -35 && x <= -28 && z >= 11 && z <= 14) {
            standing = TERRACE + 22;
            stair = Cell.SMOOTH;
        } else if (x >= -35 && x <= -32 && z >= -14 && z <= 10) {
            standing = Math.min(PLATEAU, TERRACE + 22 + (11 - z));
            stair = Cell.STAIR_NORTH;
        } else {
            return null;
        }
        if (y < MIN_Y) {
            return Cell.KEEP;
        }
        if (y >= standing) {
            return Cell.AIR;
        }
        if (y == standing - 1) {
            boolean flat = standing == TERRACE || standing == PLATEAU;
            return flat ? Cell.SMOOTH : stair;
        }
        return Cell.STRATA;
    }

    /** The carved front above gate N: pilasters, cornices, the sun ring with its eye and two four-armed reliefs. */
    private static Cell facade(int x, int y, int z) {
        int ax = Math.abs(x);
        if (ax > FACADE_HALF || y < 0 || y > FACADE_TOP + 1) {
            return null;
        }
        if (z == FACADE_Z + 1) {
            // What stands proud of the wall.
            if (ax >= FACADE_HALF - 2 && y < FACADE_TOP) {
                return y % 9 == 8 || y == 0 ? Cell.CHISELED : Cell.PILLAR;
            }
            if (y >= FACADE_TOP - 1) {
                return y == FACADE_TOP ? Cell.CUT : Cell.CHISELED;
            }
            if (y == TERRACE && ax > GATE_HALF + 1) {
                return Cell.CUT;
            }
            // The two four-armed sentinels stand a block out of their dark niches, so they read from the arena.
            return relief(ax, y) ? Cell.CHISELED : null;
        }
        if (z != FACADE_Z) {
            return null;
        }
        if (y >= FACADE_TOP - 1) {
            return Cell.BRICKS;
        }
        // The sun: a broken ring with rays round a dew crystal eye.
        double d = Math.sqrt((double) x * x + (y - 22.0) * (y - 22.0));
        if (d <= 1.5) {
            return d < 0.5 ? Cell.DEW : Cell.CHISELED;
        }
        boolean broken = x < -1 && y > 24;
        if (d >= 4.4 && d <= 5.8) {
            return broken ? Cell.BRICKS : Cell.SUN;
        }
        if (d > 5.8 && d <= 8.4 && (x == 0 || y == 22 || ax == Math.abs(y - 22))) {
            return broken ? Cell.SMOOTH : Cell.SUN;
        }
        return y == 10 || y == 29 ? Cell.CHISELED : Cell.BRICKS;
    }

    /** Whether the carved sentinel beside the sun covers (|x|, y). */
    private static boolean relief(int ax, int y) {
        int col = ax - RELIEF_X;
        int row = RELIEF_TOP - y;
        return col >= 0 && col < RELIEF[0].length() && row >= 0 && row < RELIEF.length && RELIEF[row].charAt(col) == '#';
    }

    /** The canyon out of gate Z toward the volcanoes: a sandy bed that climbs to the old terrain at its far end. */
    private static Cell canyon(int x, int y, int z, int natural) {
        if (z < 26) {
            return null;
        }
        double half = 10 + (z - 26) * 0.22 + 2.2 * Math.sin(z * 0.21) + 1.4 * Math.sin(z * 0.57 + 1.3);
        if (Math.abs(x - 2.0 * Math.sin(z * 0.09)) > half || (z < 29 && Math.abs(x) > half - 3)) {
            return null;
        }
        int floor = 0;
        if (z > 52) {
            double t = Math.min(1.0, (z - 52) / (double) (MAX_Z - 52));
            floor = (int) Math.round(Math.max(0, natural) * t);
        }
        if (y >= floor) {
            return Cell.AIR;
        }
        return y == floor - 1 ? Cell.SAND_TOP : Cell.STRATA;
    }

    /** The cliffs: a terrace round the arena, then walls up to the plateau, fading into the old terrain at the edges. */
    private static Cell rock(int x, int y, int z, int natural) {
        double r = radius(x, z);
        int top;
        // North of the facade the west terrace goes on as a gallery in the rock, to the stair into the hall.
        if (z <= FACADE_Z && z >= -34 && x >= -24 && x <= -20) {
            return y >= TERRACE && y < TERRACE + 5 ? Cell.AIR : y == TERRACE - 1 ? Cell.CUT : y >= PLATEAU ? Cell.AIR : Cell.STRATA;
        }
        boolean terrace = z > FACADE_Z && z <= 24 && Math.abs(x) <= 27 && (r <= 27.5 || Math.abs(x) >= 20);
        if (terrace) {
            top = TERRACE;
        } else {
            int ledge = (int) Math.floor(1.6 * Math.sin(x * 0.23 + z * 0.11) + 1.4 * Math.sin(z * 0.31 - x * 0.07));
            top = PLATEAU + Math.min(0, ledge);
            // The walls step back in two ledges over the terrace.
            double back = Math.max(Math.abs(x) - 27, r - 28);
            if (z > FACADE_Z && back < 6) {
                top = Math.min(top, TERRACE + 16 + (int) (back * 3));
            }
            int edge = Math.min(Math.min(x - MIN_X, MAX_X - x), Math.min(z - MIN_Z, MAX_Z - z));
            if (edge < BLEND) {
                double t = edge / (double) BLEND;
                t = t * t * (3 - 2 * t);
                top = (int) Math.round(natural + (top - natural) * t);
            }
        }
        if (y >= top) {
            return Cell.AIR;
        }
        if (y == top - 1) {
            return terrace ? Cell.CUT : Cell.SAND_TOP;
        }
        return Cell.STRATA;
    }
}
