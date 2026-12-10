package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.util.RandomSource;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.temple.SpotContext;

import java.util.ArrayList;
import java.util.List;

/**
 * Looks along the boundary for dry, fairly level land: the cloister brings a dry gully, which a lake or a mountain side
 * would spoil. Only the generator's own noise is asked, from a seeded start, so a world always gets the same column.
 */
final class VeilSiteFinder {
    /**
     * Coarse on purpose (D5, user 2026-12-09): a few seconds once per world instead of ~27 (48 took 6.4 s); the dungeon
     * under the cloister fits any land. Nearly all of it is noise columns (~30 ms each at a boundary, ~270 per search).
     */
    private static final int CANDIDATES = 24;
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
     * The first samples of every candidate on a line, asked all at once before the line is scored (the middle and the
     * corners): most rough candidates are out after these, and most of the search's time is these noise columns.
     */
    private static final int PREFETCHED = 5;

    private VeilSiteFinder() {
    }

    static int[] find(SpotContext context) {
        RandomSource random = context.random();
        double start = random.nextDouble() * Math.PI * 2.0;
        int[] best = context.onBoundary(start, 0.0);
        if (!context.hasHeights()) {
            return best;
        }
        long started = System.nanoTime();
        int bestScore = Integer.MAX_VALUE;
        // On the boundary first, then a little to either side of it, still inside the transition zone.
        double[] offsets = {0.0, -context.halfZone() / 2.0, context.halfZone() / 2.0};
        for (int o = 0; o < offsets.length && bestScore > GOOD_ENOUGH; o++) {
            prefetch(context, start, offsets[o]);
            for (int i = 0; i < CANDIDATES && bestScore > GOOD_ENOUGH; i++) {
                int[] at = context.onBoundary(start + i * Math.PI * 2.0 / CANDIDATES, offsets[o]);
                int score = score(context, at[0], at[1], bestScore);
                if (score < bestScore) {
                    bestScore = score;
                    best = at;
                }
            }
        }
        CorruptedAdventure.LOGGER.info("Veil Cloister site {} {}, unevenness {} (searched in {} ms)", best[0], best[1],
                bestScore, (System.nanoTime() - started) / 1_000_000L);
        return best;
    }

    /** The first {@link #PREFETCHED} surfaces of every candidate on this line, at once: the answers do not change. */
    private static void prefetch(SpotContext context, double start, double offset) {
        List<int[]> columns = new ArrayList<>(CANDIDATES * PREFETCHED);
        for (int i = 0; i < CANDIDATES; i++) {
            int[] at = context.onBoundary(start + i * Math.PI * 2.0 / CANDIDATES, offset);
            for (int k = 0; k < PREFETCHED; k++) {
                columns.add(new int[]{at[0] + ORDER[k][0] * SPACING, at[1] + ORDER[k][1] * SPACING});
            }
        }
        context.prefetchSurfaces(columns);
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
