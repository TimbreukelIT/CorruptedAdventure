package nl.timtoys.corruptedadventure.dungeon.plan;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.config.CommonConfig;
import nl.timtoys.corruptedadventure.dungeon.gen.ChunkIndex;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonBuilder;
import nl.timtoys.corruptedadventure.dungeon.sample.SampleBlueprint;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import nl.timtoys.corruptedadventure.worldgen.chunk.RingChunkGenerator;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;

/**
 * The plan of each dungeon of the running world, a pure function of the seed, the terrain and the blueprint; made once
 * per kind and world, before anyone needs it ({@link DungeonPreparation}), forgotten when the server stops. Whoever asks
 * while a plan is being made waits for it. Empty for a boundary without a blueprint (and without the development
 * sample): then worldgen does not change at all.
 */
public final class DungeonPlans {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The shell round an element plus the connections' block: what features must stay out of. */
    private static final int SHELL = 4;
    private static final WardenKind[] KINDS = WardenKind.values();

    /** The plan of a kind in one world: being made, or made ({@link #ready}). */
    static final class Known {
        final long seed;
        final CompletableFuture<Optional<DungeonPlan>> plan = new CompletableFuture<>();
        /** Set just before {@link #plan} completes, and before {@link #GENERATION} counts it: what the guard reads. */
        @Nullable
        volatile Optional<DungeonPlan> ready;

        Known(long seed) {
            this.seed = seed;
        }
    }

    private record Guard(long seed, int generation, List<BoundingBox> boxes) {
    }

    /** An entry, and whether its caller is the one to make it. */
    record Claim(Known known, boolean mine) {
    }

    /** Makes a plan; may throw what embedding throws. */
    interface Planner {
        Optional<DungeonPlan> make() throws Throwable;
    }

    private static final Map<WardenKind, Known> PLANS = new ConcurrentHashMap<>();
    /** Counts the plans made, so the guard knows when its boxes are out of date. */
    private static final AtomicInteger GENERATION = new AtomicInteger();
    /** Plans being made, of any world: while there are none, the feature guard never waits. */
    private static final AtomicInteger PENDING = new AtomicInteger();
    private static volatile Guard guard;

    private DungeonPlans() {
    }

    public static void register(IEventBus gameBus) {
        DungeonPreparation.register(gameBus);
        gameBus.addListener((ServerStoppedEvent event) -> {
            PLANS.clear();
            GENERATION.incrementAndGet();
            guard = null;
        });
    }

    /**
     * Starts making the plan of {@code kind} in this overworld on {@code executor} once {@code spot} is found, unless it
     * is made or being made; then builds what the first chunk would otherwise pay for. Whoever asks for the plan from
     * now on waits for this one. Server thread, when the overworld loads.
     */
    static CompletableFuture<Optional<DungeonPlan>> prepare(WardenKind kind, ServerLevel overworld,
                                                            CompletableFuture<SiteSpot> spot, Executor executor) {
        Optional<DungeonBlueprint> blueprint = blueprint(kind);
        if (blueprint.isEmpty() || !(overworld.getChunkSource().getGenerator() instanceof RingChunkGenerator generator)) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        long seed = overworld.getSeed();
        Claim claim = claim(kind, seed);
        Known known = claim.known();
        if (!claim.mine()) {
            return known.plan;
        }
        start(kind, known, spot, executor, at -> embed(kind, blueprint.get(), seed, new HeightContext(at, generator,
                overworld.getChunkSource().randomState(), overworld)));
        known.plan.thenAcceptAsync(plan -> plan.ifPresent(made -> warmUp(kind, made)), executor).exceptionally(error -> {
            // A failed plan is reported by whoever waits for it; only a failed warm-up is new here.
            if (known.ready != null) {
                LOGGER.warn("Warming up the {} dungeon failed", kind.getSerializedName(), error);
            }
            return null;
        });
        return known.plan;
    }

    /**
     * Makes the plan of a claimed entry on {@code executor} once {@code spot} is known: {@code embed} at the spot, or
     * the search's failure as the plan's.
     */
    static void start(WardenKind kind, Known known, CompletableFuture<SiteSpot> spot, Executor executor,
                      Function<SiteSpot, DungeonPlan> embed) {
        spot.whenCompleteAsync((at, error) -> make(kind, known, () -> {
            if (error != null) {
                throw unwrapped(error);
            }
            return Optional.of(embed.apply(at));
        }), executor).exceptionally(error -> {
            // Also reached after a failed search, which make has reported by then: only an entry nobody made is left.
            abandon(kind, known, unwrapped(error));
            return null;
        });
    }

    /**
     * The entry's plan was never started (the executor gave no thread): without this everyone who asks for the plan,
     * the feature guard and the stopping server among them, would wait for ever.
     */
    private static void abandon(WardenKind kind, Known known, Throwable error) {
        if (known.plan.completeExceptionally(error)) {
            PLANS.remove(kind, known);
            PENDING.decrementAndGet();
        }
    }

    private static Throwable unwrapped(Throwable error) {
        return error instanceof CompletionException && error.getCause() != null ? error.getCause() : error;
    }

    /**
     * Builds what the first chunk would otherwise pay for (the chunk index, the style, the role passes on the busiest
     * chunk), so worldgen keeps to its budget from the first chunk on.
     */
    private static void warmUp(WardenKind kind, DungeonPlan plan) {
        ChunkIndex index = ChunkIndex.of(plan);
        style(kind);
        BoundingBox world = plan.site().world(plan.bounds());
        ChunkPos busiest = null;
        int most = 0;
        for (int cx = SectionPos.blockToSectionCoord(world.minX()); cx <= SectionPos.blockToSectionCoord(world.maxX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(world.minZ()); cz <= SectionPos.blockToSectionCoord(world.maxZ()); cz++) {
                int elements = index.at(cx, cz).size();
                if (elements > most) {
                    most = elements;
                    busiest = new ChunkPos(cx, cz);
                }
            }
        }
        if (busiest != null) {
            DungeonBuilder.roles(plan, busiest);
        }
    }

    /** The blueprint of a boundary: its own, else the sample when the development switch names it. */
    public static Optional<DungeonBlueprint> blueprint(WardenKind kind) {
        Optional<DungeonBlueprint> own = DungeonBlueprints.of(kind);
        if (own.isPresent()) {
            return own;
        }
        return kind.getSerializedName().equals(CommonConfig.dungeonDevSample())
                ? Optional.of(SampleBlueprint.INSTANCE) : Optional.empty();
    }

    /** How the dungeon of a kind looks. */
    public static DungeonStyle style(WardenKind kind) {
        return blueprint(kind).map(DungeonBlueprint::style).orElse(DungeonStyle.standard());
    }

    /**
     * The plan of {@code kind} at the temple of {@code heights}' spot. Thread-safe: waits while it is being made, and
     * makes it here only if nobody did (for another seed than the running world's every time).
     */
    public static Optional<DungeonPlan> plan(WardenKind kind, long seed, HeightContext heights) {
        Known known = PLANS.get(kind);
        if (known == null || known.seed != seed) {
            if (!WardenSites.isCurrent(seed)) {
                return blueprint(kind).map(blueprint -> embed(kind, blueprint, seed, heights));
            }
            Claim claim = claim(kind, seed);
            known = claim.known();
            if (claim.mine()) {
                make(kind, known, () -> blueprint(kind).map(blueprint -> embed(kind, blueprint, seed, heights)));
            }
        }
        return await(kind, known);
    }

    /** The plan of {@code kind} in this overworld; empty outside a ring world. Server thread. */
    public static Optional<DungeonPlan> plan(WardenKind kind, ServerLevel overworld) {
        if (blueprint(kind).isEmpty() || !(overworld.getChunkSource().getGenerator() instanceof RingChunkGenerator generator)
                || !Level.OVERWORLD.equals(generator.dimension())) {
            return Optional.empty();
        }
        long seed = overworld.getSeed();
        return plan(kind, seed, new HeightContext(WardenSites.spot(kind, seed), generator,
                overworld.getChunkSource().randomState(), overworld));
    }

    /** The entry of {@code kind} for {@code seed}: the one there, or a new one that its caller must make. */
    static Claim claim(WardenKind kind, long seed) {
        Known fresh = new Known(seed);
        // Counted before anyone can see it: a guard that finds it unmade also finds PENDING above 0.
        PENDING.incrementAndGet();
        Known known = PLANS.compute(kind, (key, old) -> old != null && old.seed == seed ? old : fresh);
        if (known != fresh) {
            PENDING.decrementAndGet();
        }
        return new Claim(known, known == fresh);
    }

    static void make(WardenKind kind, Known known, Planner planner) {
        try {
            Optional<DungeonPlan> plan = planner.make();
            known.ready = plan;
            GENERATION.incrementAndGet();
            known.plan.complete(plan);
        } catch (Throwable e) {
            // The next one to ask makes it again, as it would have without this attempt.
            PLANS.remove(kind, known);
            known.plan.completeExceptionally(e);
        } finally {
            PENDING.decrementAndGet();
        }
    }

    private static Optional<DungeonPlan> await(WardenKind kind, Known known) {
        if (known.plan.isDone()) {
            return join(known.plan);
        }
        long start = System.nanoTime();
        Optional<DungeonPlan> plan = join(known.plan);
        LOGGER.debug("{} waited {} ms for the {} dungeon plan", Thread.currentThread().getName(),
                (System.nanoTime() - start) / 1_000_000, kind.getSerializedName());
        return plan;
    }

    private static <T> T join(CompletableFuture<T> future) {
        try {
            return future.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }

    /**
     * Embeds a blueprint at the temple of {@code heights}' spot, uncached: what worldgen builds, or (with an isolated
     * probe) what another seed would get.
     */
    public static DungeonPlan embed(WardenKind kind, DungeonBlueprint blueprint, long seed, HeightContext heights) {
        return embed(kind, blueprint, seed, heights, true);
    }

    /** As {@link #embed}, for a seed that is not the running world's (a sweep): its own height memory. */
    public static DungeonPlan embedIsolated(WardenKind kind, DungeonBlueprint blueprint, long seed, HeightContext heights) {
        return embed(kind, blueprint, seed, heights, false);
    }

    private static DungeonPlan embed(WardenKind kind, DungeonBlueprint blueprint, long seed, HeightContext heights,
                                     boolean shared) {
        long start = System.nanoTime();
        SiteSpot spot = heights.spot();
        int y = kind.temple().originY(heights);
        WardenSite anchor = new WardenSite(new BlockPos(spot.x(), y, spot.z()), spot.facing());
        DungeonSite site = new DungeonSite(kind, anchor, kind.temple().ports());
        TerrainProbe probe = shared ? GeneratorProbe.of(anchor, heights) : GeneratorProbe.isolated(anchor, heights);
        DungeonPlan plan = blueprint.embed(site, probe, seed);
        List<String> problems = PlanChecks.problems(blueprint.graph(), plan);
        if (!problems.isEmpty()) {
            LOGGER.warn("{} dungeon at {} breaks its rules: {}", kind.getSerializedName(), anchor.origin(), problems);
        }
        LOGGER.info("{} dungeon planned at {} in {} ms ({} elements)", kind.getSerializedName(), anchor.origin(),
                (System.nanoTime() - start) / 1_000_000, plan.elements().size());
        return plan;
    }

    /**
     * Waits for every plan of this seed still being made, so {@link #guardVolumes} knows it: no feature is placed
     * before the plans, however early its chunk generates (spawn and forced chunks while the world loads). Wherever
     * the feature is: where a plan reaches is only known once it is made ({@link PlanChecks} warns about a plan that
     * reaches too far, it does not stop it), and a feature that guessed would be placed or not by timing. Free once
     * every plan is made. Thread-safe.
     */
    public static void awaitPlans(long seed) {
        if (PENDING.get() == 0) {
            return;
        }
        for (WardenKind kind : KINDS) {
            Known known = PLANS.get(kind);
            if (known == null || known.seed != seed || known.ready != null) {
                continue;
            }
            try {
                await(kind, known);
            } catch (RuntimeException e) {
                // A plan that failed guards nothing; its structure reports the failure.
            }
        }
    }

    /** The plans being made, of any world. */
    static int pending() {
        return PENDING.get();
    }

    /**
     * World boxes round every underground element plus its rock shell, of every dungeon of this seed planned so far:
     * where features must not reach. {@link #awaitPlans} first makes sure every plan is among them.
     * Thread-safe and cheap after the first call.
     */
    public static List<BoundingBox> guardVolumes(long seed) {
        int generation = GENERATION.get();
        Guard known = guard;
        if (known != null && known.seed == seed && known.generation == generation) {
            return known.boxes;
        }
        List<BoundingBox> boxes = new ArrayList<>();
        for (Known plans : PLANS.values()) {
            Optional<DungeonPlan> ready = plans.ready;
            if (plans.seed == seed && ready != null && ready.isPresent()) {
                DungeonPlan plan = ready.get();
                for (Element element : plan.elements()) {
                    if (!element.surface()) {
                        boxes.add(plan.site().world(element.extent().inflatedBy(SHELL)));
                    }
                }
            }
        }
        List<BoundingBox> result = List.copyOf(boxes);
        guard = new Guard(seed, generation, result);
        return result;
    }
}
