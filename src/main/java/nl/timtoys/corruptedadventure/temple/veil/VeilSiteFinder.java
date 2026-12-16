package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout;
import nl.timtoys.corruptedadventure.temple.SpotContext;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks along the boundary for dry, fairly level land: the cloister brings a dry gully, which a lake or a mountain side
 * would spoil. Only the generator's own noise is asked, from a seeded start, so a world always gets the same column.
 * Only spots where De Onderkerk runs from ring 1 to ring 2 take part ({@link #runsOutward}).
 */
final class VeilSiteFinder {
    /**
     * Coarse on purpose (D5, user 2026-12-09): a few seconds once per world instead of ~27; the dungeon under the
     * cloister fits any land. Per offset round the boundary; only the spots that {@link #runsOutward} are scored (about
     * a fifth), so about as many as before that check (vflip: with 48 the sites got rougher, up to 94 where 96 find 28).
     */
    private static final int ANGLES = 96;
    /** Sample points per side and their spacing: about the whole gully with its banks, in a 3 x 3 grid. */
    private static final int SAMPLES = 1;
    private static final int SPACING = 68;
    /** The bed lies this far under the land, so the land has to stand clear of the sea. */
    private static final int CLEAR_OF_SEA = VeilCloisterLayout.SUNK + 2;
    /** A spread of heights this small is level enough to stop looking. */
    private static final int GOOD_ENOUGH = 12;
    private static final int WET = 200;
    /** The sample offsets (in steps of {@link #SPACING}) in the order they are asked. */
    private static final int[][] ORDER = sampleOrder();
    /**
     * How far (effective distance) the way in lies on the ring 1 side of the arena and the boundary, and the view arch on
     * the ring 2 side: enough that the boundary's noise between them does not tip it.
     */
    static final double LEAN = 6.0;
    /**
     * The first samples of each candidate (the middle and the corners) are asked all at once for this many candidates
     * before they are scored: most rough candidates are out after these, and nearly all of the search's time is noise
     * columns (~30 ms each at a boundary). The answers are the same, so the scoring finds the same spot.
     */
    private static final int PREFETCHED = 5;
    private static final int BATCH = 24;

    private VeilSiteFinder() {
    }

    static int[] find(SpotContext context) {
        RandomSource random = context.random();
        double start = random.nextDouble() * Math.PI * 2.0;
        List<int[]> candidates = candidates(context, start);
        if (candidates.isEmpty()) {
            CorruptedAdventure.LOGGER.warn("No spot on the boundary where De Onderkerk runs from ring 1 to ring 2");
            candidates.add(context.onBoundary(start, 0.0));
        }
        int[] best = candidates.getFirst();
        if (!context.hasHeights()) {
            return best;
        }
        long started = System.nanoTime();
        int bestScore = Integer.MAX_VALUE;
        for (int i = 0; i < candidates.size() && bestScore > GOOD_ENOUGH; i++) {
            if (i % BATCH == 0) {
                prefetch(context, candidates.subList(i, Math.min(i + BATCH, candidates.size())));
            }
            int[] at = candidates.get(i);
            int score = score(context, at[0], at[1], bestScore);
            if (score < bestScore) {
                bestScore = score;
                best = at;
            }
        }
        CorruptedAdventure.LOGGER.info("Veil Cloister site {} {}, unevenness {} ({} candidates, searched in {} ms)",
                best[0], best[1], bestScore, candidates.size(), (System.nanoTime() - started) / 1_000_000L);
        return best;
    }

    /**
     * The spots to score, in order: on the boundary first, then a little to either side of it, still inside the
     * transition zone; each time round the whole boundary from {@code start}. Only those where the way runs outward.
     */
    private static List<int[]> candidates(SpotContext context, double start) {
        double[] offsets = {0.0, -context.halfZone() / 2.0, context.halfZone() / 2.0};
        List<int[]> candidates = new ArrayList<>();
        for (double offset : offsets) {
            for (int i = 0; i < ANGLES; i++) {
                int[] at = context.onBoundary(start + i * Math.PI * 2.0 / ANGLES, offset);
                if (runsOutward(context, at[0], at[1])) {
                    candidates.add(at);
                }
            }
        }
        return candidates;
    }

    /** The first {@link #PREFETCHED} surfaces of these candidates, at once. */
    private static void prefetch(SpotContext context, List<int[]> candidates) {
        List<int[]> columns = new ArrayList<>(candidates.size() * PREFETCHED);
        for (int[] at : candidates) {
            for (int k = 0; k < PREFETCHED; k++) {
                columns.add(new int[]{at[0] + ORDER[k][0] * SPACING, at[1] + ORDER[k][1] * SPACING});
            }
        }
        context.prefetchSurfaces(columns);
    }

    /** The way the front (local +Z) faces: along the border, the gully follows the boundary. */
    static Direction front(SpotContext context, int x, int z) {
        return context.inward(x, z).getClockWise();
    }

    /**
     * Whether De Onderkerk runs from ring 1 to ring 2 with the cloister here: the culvert's mouth in the gully (the way
     * in) on the ring 1 side of both the boundary and the arena, the nearest the view arch can stand (the way out) on the
     * ring 2 side of both, each by {@link #LEAN} (asked at z 0; the arch may stand up to 4 to either side, which the
     * margin covers). The front only follows the boundary to the nearest quarter turn, so the gully may cross it at up
     * to 45 degrees (and the boundary's noise bends it more); the cloister is not symmetric, so a gully leaning the
     * wrong way cannot be turned round: on about half the boundary the way in would lie in ring 2.
     */
    static boolean runsOutward(SpotContext context, int x, int z) {
        WardenSite site = new WardenSite(new BlockPos(x, 0, z), front(context, x, z));
        double arena = distance(context, site, 0, 0);
        double in = distance(context, site, VeilDungeonLayout.MOUTH_X, VeilDungeonLayout.MOUTH_Z);
        double out = distance(context, site, VeilDungeonLayout.ARCH_NEAREST_X, 0);
        int boundary = context.boundaryRadius();
        return in <= Math.min(arena, boundary) - LEAN && out >= Math.max(arena, boundary) + LEAN;
    }

    /** The effective distance (what the ring function compares with the boundaries) of a local column's middle. */
    private static double distance(SpotContext context, WardenSite site, int x, int z) {
        BlockPos at = site.world(x, 0, z);
        return context.layout().effectiveDistance(at.getX() + 0.5, at.getZ() + 0.5);
    }

    /**
     * Lower is better; stops early once it cannot beat {@code limit}. The surfaces come first, the middle and the corners
     * leading, so a rough candidate is out after a few samples; the floor (water on the land) costs a second noise column
     * and is only asked of a candidate still in the race. Every term only grows, so the order never changes the answer.
     */
    private static int score(SpotContext context, int x, int z, int limit) {
        int seaLevel = context.seaLevel();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int penalty = 0;
        int score = 0;
        int[] surfaces = new int[ORDER.length];
        for (int k = 0; k < ORDER.length && score < limit; k++) {
            int surface = context.surface(x + ORDER[k][0] * SPACING, z + ORDER[k][1] * SPACING);
            surfaces[k] = surface;
            lowest = Math.min(lowest, surface);
            highest = Math.max(highest, surface);
            if (surface <= seaLevel + 1) {
                penalty += WET;
            }
            score = penalty + highest - lowest + 3 * Math.max(0, seaLevel + CLEAR_OF_SEA - lowest);
        }
        for (int k = 0; k < ORDER.length && score < limit; k++) {
            if (surfaces[k] > seaLevel + 1
                    && context.floor(x + ORDER[k][0] * SPACING, z + ORDER[k][1] * SPACING) < surfaces[k]) {
                penalty += WET;
                score = penalty + highest - lowest + 3 * Math.max(0, seaLevel + CLEAR_OF_SEA - lowest);
            }
        }
        return score;
    }

    private static int[][] sampleOrder() {
        List<int[]> order = new ArrayList<>();
        order.add(new int[]{0, 0});
        order.add(new int[]{-SAMPLES, -SAMPLES});
        order.add(new int[]{SAMPLES, SAMPLES});
        order.add(new int[]{-SAMPLES, SAMPLES});
        order.add(new int[]{SAMPLES, -SAMPLES});
        for (int i = -SAMPLES; i <= SAMPLES; i++) {
            for (int j = -SAMPLES; j <= SAMPLES; j++) {
                boolean corner = Math.abs(i) == SAMPLES && Math.abs(j) == SAMPLES;
                if (!corner && (i != 0 || j != 0)) {
                    order.add(new int[]{i, j});
                }
            }
        }
        return order.toArray(new int[0][]);
    }
}
