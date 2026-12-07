package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.util.RandomSource;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.temple.SpotContext;

/**
 * Looks along the boundary for dry, fairly level land: the cloister brings a dry gully, which a lake or a mountain side
 * would spoil. Only the generator's own noise is asked, from a seeded start, so a world always gets the same column.
 */
final class VeilSiteFinder {
    private static final int CANDIDATES = 96;
    /** Sample points per side and their spacing: about the whole gully with its banks. */
    private static final int SAMPLES = 2;
    private static final int SPACING = 34;
    /** The bed lies this far under the land, so the land has to stand clear of the sea. */
    private static final int CLEAR_OF_SEA = VeilCloisterLayout.SUNK + 2;
    /** A spread of heights this small is level enough to stop looking. */
    private static final int GOOD_ENOUGH = 10;
    private static final int WET = 200;

    private VeilSiteFinder() {
    }

    static int[] find(SpotContext context) {
        RandomSource random = context.random();
        double start = random.nextDouble() * Math.PI * 2.0;
        int[] best = context.onBoundary(start, 0.0);
        if (!context.hasHeights()) {
            return best;
        }
        int bestScore = Integer.MAX_VALUE;
        // On the boundary first, then a little to either side of it, still inside the transition zone.
        double[] offsets = {0.0, -context.halfZone() / 2.0, context.halfZone() / 2.0};
        for (int o = 0; o < offsets.length && bestScore > GOOD_ENOUGH; o++) {
            for (int i = 0; i < CANDIDATES && bestScore > GOOD_ENOUGH; i++) {
                int[] at = context.onBoundary(start + i * Math.PI * 2.0 / CANDIDATES, offsets[o]);
                int score = score(context, at[0], at[1], bestScore);
                if (score < bestScore) {
                    bestScore = score;
                    best = at;
                }
            }
        }
        CorruptedAdventure.LOGGER.info("Veil Cloister site {} {}, unevenness {}", best[0], best[1], bestScore);
        return best;
    }

    /** Lower is better; stops early once it cannot beat {@code limit}. */
    private static int score(SpotContext context, int x, int z, int limit) {
        int seaLevel = context.seaLevel();
        int lowest = Integer.MAX_VALUE;
        int highest = Integer.MIN_VALUE;
        int penalty = 0;
        int score = 0;
        for (int i = -SAMPLES; i <= SAMPLES && score < limit; i++) {
            for (int j = -SAMPLES; j <= SAMPLES && score < limit; j++) {
                int atX = x + i * SPACING;
                int atZ = z + j * SPACING;
                int surface = context.surface(atX, atZ);
                lowest = Math.min(lowest, surface);
                highest = Math.max(highest, surface);
                if (surface <= seaLevel + 1 || context.floor(atX, atZ) < surface) {
                    penalty += WET;
                }
                score = penalty + highest - lowest + 3 * Math.max(0, seaLevel + CLEAR_OF_SEA - lowest);
            }
        }
        return score;
    }
}
