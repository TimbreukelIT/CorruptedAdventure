package nl.timtoys.corruptedadventure.temple.sun;

/**
 * The shape of the Sun Warden's temple, an amphitheatre sunk into an eroded rock massif, as a pure function of local
 * block coordinates (plate: zegelwachter-grens2-3). Origin: the middle of the arena; y 0 is the first air layer above
 * the arena floor; +z looks down the winding canyon, toward the volcanoes of ring 3; the carved facade and its hall lie
 * at -z. Every measure of the arena follows from {@link #FLOOR_RADIUS}.
 *
 * <p>Round the floor: five tribune steps, a wall with niches, a terrace with a broken colonnade, four colossal
 * four-armed sentinels in the cliffs and the massif itself, which runs down in ledges to an irregular outline. Ways in:
 * the canyon through gate Z, and from the top two flights down the west wall, a gallery and a stair into the hall.
 */
public final class SunTempleShape {
    /** The fighting floor: 47 blocks across. */
    public static final double FLOOR_RADIUS = 23.4;
    private static final int STEPS = 5;
    private static final double STEP_WIDTH = 1.2;
    /** Foot of the wall behind the tribune. */
    public static final double ARENA_RADIUS = FLOOR_RADIUS + STEPS * STEP_WIDTH;
    private static final double TERRACE_RADIUS = ARENA_RADIUS + 8.0;

    /** Standing height of the terrace and of the massif's highest ledges. */
    public static final int TERRACE = 14;
    public static final int PLATEAU = 36;
    public static final int GATE_HALF = 3;
    public static final int GATE_HEIGHT = 7;
    /** |z| of the grilles that close the two gates; the banked sand lies one further out. */
    public static final int GATE_Z = (int) ARENA_RADIUS + 2;

    /** Nothing the temple builds itself lies further from the middle than this, in x or z. */
    public static final int EXTENT = 70;
    /** Deepest layer the temple sets; below it the world stays. */
    public static final int MIN_Y = -6;
    /** Mountains over the massif are cut off up to here. */
    public static final int CLEAR_TOP = 90;

    private static final int FACADE_Z = -((int) ARENA_RADIUS + 5);
    private static final int FACADE_HALF = 20;
    private static final int FACADE_TOP = 34;

    private static final double PILLAR_RING = FLOOR_RADIUS * 0.73;
    /** Heights of the eight pillars; the four that fall in phase 2 are the tall ones. */
    private static final int[] PILLAR_HEIGHTS = {11, 12, 8, 11, 6, 12, 9, 13};
    private static final int[] FALLING = {1, 3, 5, 7};
    /** The pillar that already lies broken, and the one that lost its capital. */
    private static final int BROKEN = 4;
    private static final int HEADLESS = 2;
    private static final int[][] PILLARS = pillarCentres();
    private static final int SOCKET = (int) Math.round(FLOOR_RADIUS * 0.26);
    private static final int[][] SOCKETS = {{-SOCKET, -SOCKET}, {SOCKET, -SOCKET}, {SOCKET, SOCKET}, {-SOCKET, SOCKET}};

    /** Bearings of the colossi, in degrees from +x towards +z. */
    private static final double[] COLOSSI = {-148.0, -32.0, 38.0, 142.0};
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
        /** Wind-blown sand: the tops of the massif, the canyon bed and the drifts. */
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
        /** A fallen piece, half a block high. */
        SLAB,
        /** The white corruption creeping through the stone. */
        VEIN,
        /** Stairs; the suffix is the side the step rises to. */
        STAIR_EAST,
        STAIR_WEST,
        STAIR_NORTH,
        STAIR_SOUTH
    }

    private SunTempleShape() {
    }

    private static int[][] pillarCentres() {
        int[][] centres = new int[8][];
        for (int i = 0; i < centres.length; i++) {
            double angle = Math.toRadians(22.5 + 45.0 * i);
            centres[i] = new int[] {(int) Math.round(Math.cos(angle) * PILLAR_RING),
                    (int) Math.round(Math.sin(angle) * PILLAR_RING)};
        }
        return centres;
    }

    /** The centres of the eight pillars, each on a 3 x 3 foot. */
    public static int[][] pillars() {
        return PILLARS;
    }

    public static int pillarHeight(int index) {
        return PILLAR_HEIGHTS[index];
    }

    public static int[] fallingPillars() {
        return FALLING;
    }

    public static int[][] sockets() {
        return SOCKETS;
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
            if (Math.abs(x - PILLARS[i][0]) <= 1 && Math.abs(z - PILLARS[i][1]) <= 1) {
                return i;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------------------------------------ outline

    /** How far the massif reaches in a direction: ragged, longer behind the facade, over the west stairs and south. */
    private static double rim(double angle) {
        double ragged = 3.0 * Math.sin(3 * angle + 1.3) + 2.0 * Math.sin(5 * angle + 0.4) + 1.2 * Math.sin(11 * angle + 2.0);
        return 53.0 + ragged + bulge(angle, -Math.PI / 2, 9.0) + bulge(angle, Math.PI, 5.0) + bulge(angle, Math.PI / 2, 5.0);
    }

    private static double bulge(double angle, double towards, double size) {
        double c = Math.max(0.0, Math.cos(angle - towards));
        return size * c * c * c * c;
    }

    /** Blocks outside the temple's own ground; 0 or less inside it. */
    public static double outside(int x, int z) {
        double blob = radius(x, z) - rim(Math.atan2(z, x));
        // The hall, its stair and the gallery are always the temple's own.
        double hall = Math.hypot(Math.max(0, Math.max(-31 - x, x - 13)), Math.max(0, Math.max(-60 - z, z - FACADE_Z)));
        // Ragged outward, so no straight edge of that box shows in the land.
        hall -= noise(x, z, 6.0, 26) * 7.0;
        return Math.max(Math.abs(x), Math.abs(z)) > EXTENT ? Math.max(1.0, blob) : Math.min(blob, hall);
    }

    public static boolean inFootprint(int x, int z) {
        return outside(x, z) <= 0.0;
    }

    /** The massif's height where it meets the land, in direction (x, z). */
    public static int rimHeight(int x, int z) {
        double angle = Math.atan2(z, x);
        return (int) Math.round(12 + 6 * Math.sin(2 * angle + 0.8) + 3 * Math.sin(5 * angle));
    }

    // ------------------------------------------------------------------------------------------------ noise

    private static double hash(int x, int y, int salt) {
        long h = x * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ salt * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 31)) * 0x7FB5D329728EA185L;
        h = (h ^ (h >>> 27)) * 0x81DADEF4BC2DD44DL;
        return ((h ^ (h >>> 33)) >>> 11) * 0x1.0p-53;
    }

    private static double noise(int x, int y, double scale, int salt) {
        double fx = x / scale;
        double fy = y / scale;
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        double tx = fx - x0;
        double ty = fy - y0;
        tx = tx * tx * (3 - 2 * tx);
        ty = ty * ty * (3 - 2 * ty);
        double low = hash(x0, y0, salt) * (1 - tx) + hash(x0 + 1, y0, salt) * tx;
        double high = hash(x0, y0 + 1, salt) * (1 - tx) + hash(x0 + 1, y0 + 1, salt) * tx;
        return low * (1 - ty) + high * ty;
    }

    // ------------------------------------------------------------------------------------------------ the block

    /** The block at local (x, y, z). */
    public static Cell at(int x, int y, int z) {
        if (y < MIN_Y || y > CLEAR_TOP || !inFootprint(x, z)) {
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
            cell = canyon(x, y, z);
        }
        if (cell == null) {
            cell = colossus(x, y, z);
        }
        if (cell == null) {
            cell = surround(x, y, z, r);
        }
        return cell;
    }

    // ------------------------------------------------------------------------------------------------ arena

    private static boolean gateLane(int x, int z) {
        return Math.abs(x) <= GATE_HALF && Math.abs(z) > FLOOR_RADIUS - 4;
    }

    private static Cell arena(int x, int y, int z, double r) {
        int step = gateLane(x, z) || r <= FLOOR_RADIUS ? 0
                : Math.min(STEPS, (int) Math.ceil((r - FLOOR_RADIUS) / STEP_WIDTH));
        if (y >= step) {
            if (step == 0) {
                Cell pillar = pillar(x, y, z);
                return pillar != null ? pillar : Cell.AIR;
            }
            // Fallen pieces on the tribune.
            return y == step && noise(x, z, 4.0, 3) > 0.70 && hash(x, z, 4) > 0.45 ? Cell.SLAB : Cell.AIR;
        }
        if (step > 0) {
            if (y < step - 1) {
                return Cell.BRICKS;
            }
            if (noise(x, z, 5.0, 2) > 0.62) {
                return Cell.SAND_TOP;
            }
            return step == STEPS ? Cell.CHISELED : step % 2 == 0 ? Cell.SMOOTH : Cell.CUT;
        }
        return y == -1 ? floorPattern(x, z, r) : Cell.BRICKS;
    }

    /** The sun seal: a dew eye, a gold disc, twelve rays long and short in turn, two rings and a toothed border. */
    private static Cell floorPattern(int x, int z, double r) {
        // Sand has blown in along the edge, and white cracks run in from the volcano side.
        if (r > FLOOR_RADIUS - 5 && noise(x, z, 5.0, 5) > 0.72 - (r - FLOOR_RADIUS + 5) * 0.03) {
            return Cell.SAND_TOP;
        }
        if (z > 5 && Math.abs(x - 4 - 5.0 * noise(z, 0, 4.0, 6)) < 0.5 && hash(x, z, 7) > 0.4) {
            return Cell.VEIN;
        }
        if (r < 0.5) {
            return Cell.DEW;
        }
        if (r <= 2.5) {
            return Cell.CHISELED;
        }
        if (r <= 4.6) {
            return Cell.SUN;
        }
        double sector = Math.PI / 6;
        double angle = Math.atan2(z, x);
        long ray = Math.round(angle / sector);
        double across = Math.abs(r * Math.sin(angle - ray * sector));
        double length = FLOOR_RADIUS * (Math.floorMod(ray, 2) == 0 ? 0.78 : 0.6);
        if (r <= length && across <= 0.4 + 2.2 * (1 - (r - 4.6) / (length - 4.6))) {
            return Cell.FLOOR_STRIPE;
        }
        if (Math.abs(r - FLOOR_RADIUS * 0.83) <= 0.8) {
            return Cell.FLOOR_STRIPE;
        }
        if (r > FLOOR_RADIUS - 1.6) {
            return Math.floorMod(Math.round(angle * 18), 3) == 0 ? Cell.CHISELED : Cell.FLOOR_MARK;
        }
        return Math.abs(r - 6.5) <= 0.6 ? Cell.FLOOR_MARK : Cell.FLOOR;
    }

    /** The eight pillars (foot, shaft, capital with a lamp on top) and the shaft that has already come down. */
    private static Cell pillar(int x, int y, int z) {
        if (y >= 0 && y <= 1 && z >= PILLARS[BROKEN][1] && z <= PILLARS[BROKEN][1] + 1
                && x - PILLARS[BROKEN][0] >= 3 && x - PILLARS[BROKEN][0] <= 7 && !(y == 1 && hash(x, z, 8) > 0.4)) {
            return Cell.PILLAR;
        }
        int index = pillarAt(x, z);
        if (index < 0) {
            return null;
        }
        int dx = x - PILLARS[index][0];
        int dz = z - PILLARS[index][1];
        int height = PILLAR_HEIGHTS[index];
        boolean shaft = Math.abs(dx) + Math.abs(dz) <= 1;
        if (y == 0) {
            return Cell.CHISELED;
        }
        if (index == BROKEN) {
            return shaft && y < height - (int) (hash(x, z, 9) * 3) ? Cell.PILLAR : null;
        }
        if (y >= height) {
            return y == height && index != HEADLESS && dx == 0 && dz == 0 ? Cell.LAMP : null;
        }
        if (index != HEADLESS && y >= height - 2) {
            return y == height - 1 ? Cell.CHISELED : Cell.CUT;
        }
        if (y == 1) {
            return Cell.CUT;
        }
        return shaft ? (y % 4 == 0 ? Cell.CUT : Cell.PILLAR) : null;
    }

    // ------------------------------------------------------------------------------------------------ ways

    private static Cell gates(int x, int y, int z) {
        if (Math.abs(x) > GATE_HALF + 1 || Math.abs(z) > GATE_Z + 3 || z < FACADE_Z) {
            return null;
        }
        if (Math.abs(x) == GATE_HALF + 1) {
            return y >= 0 && y <= GATE_HEIGHT ? (y == GATE_HEIGHT - 2 ? Cell.LAMP : Cell.CHISELED) : null;
        }
        if (y >= 0 && y < GATE_HEIGHT) {
            return Cell.AIR;
        }
        if (y == GATE_HEIGHT) {
            return Cell.CHISELED;
        }
        return y == -1 ? Cell.FLOOR_MARK : null;
    }

    private static Cell hall(int x, int y, int z) {
        int back = FACADE_Z - 22;
        if (Math.abs(x) > 9 || z < back || z > FACADE_Z - 1) {
            return null;
        }
        if (Math.abs(x) == 9 || z == back) {
            if (y < -1 || y > 12) {
                return null;
            }
            if (x == -9 && z >= -47 && z <= -45 && y >= 0 && y <= 3) {
                return null; // the side stair breaks through here
            }
            return y == 0 || y == 11 ? Cell.CHISELED : y == 6 && Math.floorMod(x + z, 6) == 0 ? Cell.LAMP : Cell.BRICKS;
        }
        if (y == -1) {
            return Math.abs(x) <= 2 ? Cell.FLOOR_MARK : noise(x, z, 4.0, 10) > 0.68 ? Cell.SAND_TOP : Cell.SMOOTH;
        }
        if (y == 12) {
            return Math.floorMod(z, 5) == 0 ? Cell.CHISELED : Cell.CUT;
        }
        if (y < 0 || y > 12) {
            return null;
        }
        // Two rows of columns with a lamp in their capitals.
        if (Math.abs(x) == 5 && Math.floorMod(z - back - 4, 6) == 0) {
            return y == 8 ? Cell.LAMP : y == 0 || y == 11 ? Cell.CHISELED : Cell.PILLAR;
        }
        // The old offering table against the back wall.
        if (Math.abs(x) <= 2 && z == back + 1) {
            return y == 0 ? Cell.CHISELED : y == 1 && x == 0 ? Cell.DEW : Cell.AIR;
        }
        return Cell.AIR;
    }

    /** The stair through the rock from the gallery down into the hall, three wide. */
    private static Cell sideStair(int x, int y, int z) {
        if (x < -23 || x > -9 || z < -48 || z > -44) {
            return null;
        }
        int step = Math.min(TERRACE, -9 - x);
        if (z == -48 || z == -44) {
            return y >= step - 1 && y <= step + 4 && x > -23 ? Cell.BRICKS : null;
        }
        if (y == step - 1) {
            return step == 0 ? Cell.SMOOTH : Cell.STAIR_WEST;
        }
        if (y >= step && y < step + 4) {
            return x == -16 && z == -47 && y == step + 3 ? Cell.LAMP : Cell.AIR;
        }
        if (y == step + 4 && x > -23) {
            return Cell.CUT;
        }
        return y >= 0 && y < step - 1 ? Cell.STRATA : null;
    }

    /**
     * The two flights cut into the west cliff: the first rises southward from the terrace, a landing, the second rises
     * northward to the top of the massif.
     */
    private static Cell wallStairs(int x, int y, int z) {
        int half = TERRACE + 11;
        int standing;
        Cell stair;
        if (x >= -41 && x <= -38 && z >= -9 && z <= 5) {
            standing = TERRACE + Math.max(0, Math.min(11, z + 6));
            stair = Cell.STAIR_SOUTH;
        } else if (x >= -45 && x <= -38 && z >= 6 && z <= 9) {
            standing = half;
            stair = Cell.SMOOTH;
        } else if (x >= -45 && x <= -42 && z >= -9 && z <= 5) {
            standing = Math.min(PLATEAU, half + 6 - z);
            stair = Cell.STAIR_NORTH;
        } else {
            return null;
        }
        if (y >= standing) {
            return Cell.AIR;
        }
        if (y == standing - 1) {
            return standing == TERRACE || standing == PLATEAU || standing == half && z >= 6 ? Cell.SMOOTH : stair;
        }
        return Cell.STRATA;
    }

    // ------------------------------------------------------------------------------------------------ facade

    /**
     * The front carved out of the cliff behind gate N, in layers of depth ({@code d}: towards the arena): two great
     * columns, pilasters and cornices, the sun and two four-armed sentinels sunk in niches, under a broken gable.
     */
    private static Cell facade(int x, int y, int z) {
        int ax = Math.abs(x);
        int d = z - FACADE_Z;
        if (ax > FACADE_HALF) {
            return null;
        }
        if (d > 0) {
            return z < 0 ? forecourt(x, y, z, ax, d) : null;
        }
        if (d < -3 || y < 0 || y > FACADE_TOP + 4) {
            return null;
        }
        int gable = FACADE_TOP + Math.max(0, 4 - Math.max(0, ax - 3) / 3);
        if (y > gable || fallen(x, y)) {
            return d == 0 ? Cell.AIR : Cell.STRATA;
        }
        // The sun: a disc sunk two deep, its broken ring and rays proud of it, round a dew eye.
        double sun = Math.hypot(x, y - 23.0);
        if (sun <= 7.6) {
            boolean ring = sun >= 4.2 && sun <= 5.8 || sun > 5.8 && (x == 0 || y == 23 || ax == Math.abs(y - 23));
            if (d == 0) {
                return ring && !(x < -1 && y > 25) ? Cell.SUN : Cell.AIR;
            }
            if (d == -1) {
                return sun < 0.5 ? Cell.DEW : sun <= 1.5 ? Cell.CHISELED : Cell.AIR;
            }
            return ring ? Cell.CUT : Cell.BRICKS;
        }
        // The sentinels' niches, arched.
        if (ax >= 8 && ax <= 18 && y >= 15 && y <= 30 && !(y > 27 && Math.abs(ax - 13) > 32 - y)) {
            if (d >= -1) {
                boolean figure = relief(ax - 8, 29 - y) && (d == -1 || ax >= 11 && ax <= 15);
                return figure ? Cell.CHISELED : y == 15 ? Cell.CUT : Cell.AIR;
            }
            return Cell.BRICKS;
        }
        if (y >= FACADE_TOP - 1) {
            return Cell.CHISELED;
        }
        // Bands of the rock still show where the carving has weathered away.
        if (noise(x, y, 4.0, 12) > 0.74) {
            return Cell.STRATA;
        }
        return y == 13 || y == 31 ? Cell.CHISELED : ax % 6 == 1 ? Cell.CUT : Cell.BRICKS;
    }

    /** What stands in front of the facade wall: the podium at the top tribune's height and what rests on it. */
    private static Cell forecourt(int x, int y, int z, int ax, int d) {
        if (y < STEPS) {
            return y == STEPS - 1 ? Cell.CUT : Cell.BRICKS;
        }
        // Two great columns beside the gate, one snapped.
        int top = x < 0 ? FACADE_TOP - 4 : 19;
        if (ax >= 6 && ax <= 8 && d <= 3 && y <= top) {
            if (y <= STEPS + 1 || x < 0 && y >= top - 1) {
                return Cell.CHISELED;
            }
            boolean corner = Math.abs(ax - 7) == 1 && Math.abs(d - 2) == 1;
            return corner || x > 0 && y > top - (int) (hash(x, z, 13) * 4) ? Cell.AIR : y % 7 == 0 ? Cell.CUT : Cell.PILLAR;
        }
        if (x < 0 && ax == 7 && d == 2 && y == top + 1) {
            return Cell.LAMP;
        }
        if (d == 1 && !fallen(x, y)) {
            if (ax >= FACADE_HALF - 2 && y < FACADE_TOP) {
                return y % 9 == 8 || y == STEPS ? Cell.CHISELED : Cell.PILLAR;
            }
            if (y == 13 || y == 31 || y == FACADE_TOP - 1) {
                return Cell.CUT;
            }
        }
        // What has come down lies at the foot of the broken side.
        double pile = 5.0 - Math.hypot(x - 14, (d - 2) * 1.5) * 0.6 + noise(x, z, 2.5, 14) * 2 - 1;
        if (y < STEPS + pile) {
            return hash(x * 31 + z, y, 15) > 0.5 ? Cell.CUT : Cell.STRATA;
        }
        return Cell.AIR;
    }

    private static boolean fallen(int x, int y) {
        return x > 5 && y > FACADE_TOP + 5 - (x - 5) * 0.9 + (noise(x, y, 2.5, 16) - 0.5) * 5;
    }

    private static boolean relief(int col, int row) {
        return col >= 0 && col < RELIEF[0].length() && row >= 0 && row < RELIEF.length && RELIEF[row].charAt(col) == '#';
    }

    // ------------------------------------------------------------------------------------------------ canyon

    private static double canyonMiddle(int z) {
        return 8.0 * Math.sin((z - GATE_Z) * 0.085);
    }

    /** Whether (x, y, z) lies in the winding canyon behind gate Z; its walls step back the higher they go. */
    public static boolean inCanyon(int x, int y, int z) {
        if (z < GATE_Z + 3 || y < 0) {
            return false;
        }
        double half = 5.0 + (z - GATE_Z) * 0.1 + (y / 5) * 1.8 + (noise(z, y / 3, 5.0, 17) - 0.5) * 5.0;
        return Math.abs(x - canyonMiddle(z)) <= Math.max(3.5, half);
    }

    private static Cell canyon(int x, int y, int z) {
        if (inCanyon(x, y, z)) {
            return Cell.AIR;
        }
        return y == -1 && inCanyon(x, 0, z) ? Cell.SAND_TOP : null;
    }

    // ------------------------------------------------------------------------------------------------ colossi

    private static Cell colossus(int x, int y, int z) {
        for (double bearing : COLOSSI) {
            double cos = Math.cos(Math.toRadians(bearing));
            double sin = Math.sin(Math.toRadians(bearing));
            double out = x * cos + z * sin - TERRACE_RADIUS;
            int u = (int) Math.round(z * cos - x * sin);
            if (out < -0.5 || out > 6.5 || Math.abs(u) > 8 || y < TERRACE - 1) {
                continue;
            }
            if (y == TERRACE - 1) {
                return Cell.CHISELED;
            }
            int row = TERRACE + 18 - y;
            // A pointed arch over the niche.
            if (row >= -1 && Math.abs(u) <= 7 && !(row < 4 && Math.abs(u) > row + 3)) {
                // The carved sentinel, a size larger than its pattern, standing well out of its niche.
                boolean body = relief((int) Math.round(u / 1.3) + 5, Math.floorDiv(row * 15, 18))
                        && out >= (Math.abs(u) <= 3 ? 0.5 : 2.0);
                boolean plinth = row > 17 && Math.abs(u) <= 6 && out >= 0.0;
                // A solid head with burning eyes, and the sun's disc on the wall behind it: that makes the figure read.
                if (row >= 0 && row <= 4 && Math.abs(u) <= 2 && out >= 0.5) {
                    return row == 2 && Math.abs(u) == 1 && out < 1.5 ? Cell.LAMP : Cell.CHISELED;
                }
                boolean halo = out > 5.0 && Math.abs(Math.hypot(u, row - 2) - 5.0) < 0.8;
                return body ? (Math.abs(u) > 3 ? Cell.CHISELED : Cell.SMOOTH) : plinth ? Cell.CUT
                        : halo ? Cell.SUN : out > 5.0 ? Cell.BRICKS : Cell.AIR;
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ surround

    private static boolean onTerrace(int x, int z, double r) {
        return z > FACADE_Z && (r <= TERRACE_RADIUS || x >= -38 && x < 0 && Math.abs(z) <= 12);
    }

    /** The wall behind the tribune, the terrace with its colonnade, and the massif beyond. */
    private static Cell surround(int x, int y, int z, double r) {
        // The gallery from the terrace to the stair into the hall.
        if (x >= -27 && x <= -23 && z >= -48 && z <= -24) {
            if (y >= TERRACE && y < TERRACE + 5) {
                return y == TERRACE + 3 && x == -27 && z % 7 == 0 ? Cell.LAMP : Cell.AIR;
            }
            if (y == TERRACE - 1) {
                return Cell.CUT;
            }
        }
        if (onTerrace(x, z, r)) {
            return terrace(x, y, z, r);
        }
        int top = massif(x, z, r);
        if (y >= top) {
            return Cell.AIR;
        }
        return y == top - 1 && noise(x, z, 6.0, 18) > 0.4 ? Cell.SAND_TOP : Cell.STRATA;
    }

    private static Cell terrace(int x, int y, int z, double r) {
        double arc = Math.atan2(z, x) * r;
        double bay = arc - Math.floor(arc / 8.0) * 8.0;
        // Niches in the wall over the tribune, every other one with a lamp.
        if (r <= ARENA_RADIUS + 2.0 && y >= STEPS + 1 && y <= STEPS + 5 && bay > 2.0 && bay < 6.0
                && !(y == STEPS + 5 && (bay < 3.0 || bay > 5.0))) {
            if (y == STEPS + 1 && r > ARENA_RADIUS + 1.0) {
                return Math.floorMod((int) Math.floor(arc / 8.0), 2) == 0 ? Cell.LAMP : Cell.SLAB;
            }
            return Cell.AIR;
        }
        if (y < TERRACE) {
            if (y == TERRACE - 1) {
                return noise(x, z, 5.0, 19) > 0.66 ? Cell.SAND_TOP : Cell.CUT;
            }
            if (r <= ARENA_RADIUS + 3.0) {
                // Pilasters between the niches, and a cornice under the terrace.
                if (y == TERRACE - 2 || y == STEPS) {
                    return Cell.CHISELED;
                }
                return bay < 1.0 || bay > 7.0 ? Cell.PILLAR : noise(x, y + z, 5.0, 20) > 0.7 ? Cell.STRATA : Cell.BRICKS;
            }
            return Cell.STRATA;
        }
        // The colonnade along the inner edge: posts of unequal height, the lintel only where it survived.
        if (r <= ARENA_RADIUS + 2.0 && !beforeColossus(x, z)) {
            long post = Math.round(arc / 8.0);
            if (Math.abs(arc - post * 8.0) <= 1.0) {
                if (y < TERRACE + postHeight(post)) {
                    return y == TERRACE || y == TERRACE + 5 ? Cell.CHISELED : Cell.PILLAR;
                }
            } else if (y == TERRACE + 6) {
                // A lintel only between two posts that still stand to their full height.
                long left = (long) Math.floor(arc / 8.0);
                if (postHeight(left) == 6 && postHeight(left + 1) == 6) {
                    return Cell.CUT;
                }
            }
        }
        return Cell.AIR;
    }

    private static boolean beforeColossus(int x, int z) {
        for (double bearing : COLOSSI) {
            double cos = Math.cos(Math.toRadians(bearing));
            double sin = Math.sin(Math.toRadians(bearing));
            if (x * cos + z * sin > 0 && Math.abs(z * cos - x * sin) <= 8) {
                return true;
            }
        }
        return false;
    }

    private static int postHeight(long post) {
        double h = hash((int) post, 0, 21);
        return h > 0.4 ? 6 : 2 + (int) (h * 10);
    }

    /** The massif's standing height: high round the arena, in eroded ledges down to its ragged rim. */
    private static int massif(int x, int z, double r) {
        double inward = Math.max(0.0, Math.min(1.0, (rim(Math.atan2(z, x)) - r) / 15.0));
        int low = rimHeight(x, z);
        double height = low + (PLATEAU - low) * inward * inward * (3 - 2 * inward)
                + (noise(x, z, 11.0, 22) - 0.5) * 14 + (noise(x, z, 4.0, 23) - 0.5) * 5;
        // Over the terrace the cliff steps back, except where a colossus needs its buttress.
        double back = r - TERRACE_RADIUS;
        boolean buttress = buttress(x, z);
        if (buttress && back < 9) {
            height = Math.max(height, PLATEAU - 5 + noise(x, z, 7.0, 28) * 8);
        } else if (back < 8 && z > FACADE_Z) {
            height = Math.min(height, TERRACE + 7 + back * 2.5 + noise(x, z, 5.0, 24) * 5);
        }
        double warp = noise(x, z, 13.0, 25) * 4;
        int ledged = (int) (Math.floor((height + warp) / 4.0) * 4.0 - warp) + 2;
        return Math.max(3, Math.min(PLATEAU + 3, ledged));
    }

    private static boolean buttress(int x, int z) {
        for (double bearing : COLOSSI) {
            double cos = Math.cos(Math.toRadians(bearing));
            double sin = Math.sin(Math.toRadians(bearing));
            if (x * cos + z * sin > 0 && Math.abs(z * cos - x * sin) <= 6 + noise(x, z, 5.0, 27) * 7) {
                return true;
            }
        }
        return false;
    }
}
