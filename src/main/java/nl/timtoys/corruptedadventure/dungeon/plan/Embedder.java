package nl.timtoys.corruptedadventure.dungeon.plan;

import java.util.concurrent.atomic.AtomicLong;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Generate and test: candidates in a fixed order, the first that fits wins, and a fixed fallback when none does, so a
 * seed always gives the same plan and every seed gives one.
 */
public final class Embedder {
    private static final AtomicLong FALLBACKS = new AtomicLong();

    private Embedder() {
    }

    /** @param candidate the candidate for try {@code i} (0 first); use {@link #subSeed} for its randomness */
    public static <T> T firstFit(long seed, int tries, IntFunction<T> candidate, Predicate<T> fits, Supplier<T> fallback) {
        for (int i = 0; i < tries; i++) {
            T t = candidate.apply(i);
            if (fits.test(t)) {
                return t;
            }
        }
        FALLBACKS.incrementAndGet();
        return fallback.get();
    }

    /** A seed of its own for try {@code i}. */
    public static long subSeed(long seed, int i) {
        long h = seed + 0x9E3779B97F4A7C15L * (i + 1);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return h ^ (h >>> 31);
    }

    /** How many embeddings fell back since the start: for sweeps and tests. */
    public static long fallbacks() {
        return FALLBACKS.get();
    }
}
