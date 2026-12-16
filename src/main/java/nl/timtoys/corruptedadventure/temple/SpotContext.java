package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import nl.timtoys.corruptedadventure.worldgen.chunk.IslandFields;
import nl.timtoys.corruptedadventure.worldgen.densityfunction.IslandField;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * What a temple picks its place from: the world seed, the ring layout and the overworld's natural heights. Everything is
 * the same for the same world, so every caller finds the same spot.
 *
 * @param level the overworld whose heights are asked, null without a running server; taken when the context is made,
 *              so a search on another thread never reads the server's level map while the server adds levels to it
 */
public record SpotContext(WardenKind kind, long seed, RingLayout layout, @Nullable ServerLevel level) {
    private static final long SALT = 0x5EA13A4DL;
    private static final AtomicInteger THREADS = new AtomicInteger();
    /**
     * Threads of their own for {@link #prefetchSurfaces}: they only ask the generator for heights and never wait for
     * anything, so a search on any thread can wait for them. They end when idle.
     */
    private static final ThreadPoolExecutor PREFETCH = prefetchPool();

    /** With the running server's overworld, if any. */
    public SpotContext(WardenKind kind, long seed, RingLayout layout) {
        this(kind, seed, layout, overworld());
    }

    /** A seeded random of this kind; a new one with the same sequence every call. */
    public RandomSource random() {
        return new XoroshiroRandomSource(seed ^ SALT, kind.seal() * 0x9E3779B97F4A7C15L);
    }

    /** The radius of this warden's boundary, before the boundary noise. */
    public int boundaryRadius() {
        return layout.settings().ringOuterRadii().get(kind.seal() - 1);
    }

    /** Half the width of the transition zone of this boundary. */
    public int halfZone() {
        return layout.settings().transitionWidth(kind.seal() - 1) / 2;
    }

    /** The overworld column at {@code angle} (radians) whose effective distance is the boundary plus {@code offset}. */
    public int[] onBoundary(double angle, double offset) {
        double target = boundaryRadius() + offset;
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double low = target - layout.settings().boundaryNoise() - 8;
        double high = target + layout.settings().boundaryNoise() + 8;
        for (int i = 0; i < 24; i++) {
            double middle = (low + high) / 2.0;
            if (layout.effectiveDistance(middle * cos, middle * sin) < target) {
                low = middle;
            } else {
                high = middle;
            }
        }
        return new int[]{Mth.floor(low * cos), Mth.floor(low * sin)};
    }

    /** The side of the temple that looks towards the world's centre, where the players come from. */
    public Direction inward(int x, int z) {
        return Direction.getNearest(-x, 0, -z);
    }

    public SiteSpot defaultSpot() {
        int[] at = onBoundary(random().nextDouble() * Math.PI * 2.0, 0.0);
        return new SiteSpot(at[0], at[1], inward(at[0], at[1]));
    }

    /**
     * Whether {@link #surface} and {@link #floor} answer: false only without a running server (unit tests); take the
     * default spot then.
     */
    public boolean hasHeights() {
        return level != null;
    }

    /**
     * The first free y above ground or water of the natural terrain (noise only, no features). Remembered per column,
     * but a new column costs a whole noise column: sample some hundreds of points, not every block.
     */
    public int surface(int x, int z) {
        return height(x, z, Heightmap.Types.WORLD_SURFACE_WG);
    }

    /** As {@link #surface}, the first free y above the ground under water too. */
    public int floor(int x, int z) {
        return height(x, z, Heightmap.Types.OCEAN_FLOOR_WG);
    }

    /**
     * Asks the surfaces of these columns all at once and returns when every one is known: a search that will ask most
     * of them then waits about as many times less as there are threads (one noise column costs ~30 ms at a boundary).
     * Each answer is what {@link #surface} gives for that column, so the search finds what it would have found asking
     * one by one. Only for the running world's overworld, whose heights are remembered.
     */
    public void prefetchSurfaces(List<int[]> columns) {
        if (level == null || !WardenSites.remembers(level.getChunkSource().randomState())) {
            return;
        }
        List<CompletableFuture<Void>> asked = new ArrayList<>(columns.size());
        for (int[] column : columns) {
            // A failure here is the search's own to meet: it asks the column again itself.
            asked.add(CompletableFuture.runAsync(() -> surface(column[0], column[1]), PREFETCH).exceptionally(error -> null));
        }
        CompletableFuture.allOf(asked.toArray(CompletableFuture[]::new)).join();
    }

    private static ThreadPoolExecutor prefetchPool() {
        int threads = Math.max(1, Math.min(8, Runtime.getRuntime().availableProcessors() - 1));
        ThreadPoolExecutor pool = new ThreadPoolExecutor(threads, threads, 30, TimeUnit.SECONDS, new LinkedBlockingQueue<>(),
                task -> {
                    Thread thread = new Thread(task, "ca-temple-heights-" + THREADS.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
        pool.allowCoreThreadTimeOut(true);
        return pool;
    }

    public int seaLevel() {
        return level.getChunkSource().getGenerator().getSeaLevel();
    }

    private int height(int x, int z, Heightmap.Types type) {
        // Keyed by the level's terrain, not this context's seed: a sweep asks the running world's terrain for other seeds.
        RandomState terrain = level.getChunkSource().randomState();
        return WardenSites.sampled(terrain, type, x, z, () -> level.getChunkSource().getGenerator()
                .getBaseHeight(x, z, type, level, terrain));
    }

    @Nullable
    private static ServerLevel overworld() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        return server == null ? null : server.overworld();
    }

    /** Ring 4's terrain (the horseshoe gorges of {@code verdant_falls}), null outside a ring world. */
    @Nullable
    public IslandField islands() {
        return IslandFields.current(Level.OVERWORLD);
    }
}
