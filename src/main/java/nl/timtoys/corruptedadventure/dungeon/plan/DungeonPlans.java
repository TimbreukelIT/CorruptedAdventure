package nl.timtoys.corruptedadventure.dungeon.plan;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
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
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * The plan of each dungeon of the running world, a pure function of the seed, the terrain and the blueprint; cached
 * like {@code WardenSites}: once per kind, computed again only for another seed, forgotten when the server stops.
 * Empty for a boundary without a blueprint (and without the development sample): then worldgen does not change at all.
 */
public final class DungeonPlans {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** The shell round an element plus the connections' block: what features must stay out of. */
    private static final int SHELL = 4;

    private record Known(long seed, Optional<DungeonPlan> plan) {
    }

    private record Guard(long seed, int generation, List<BoundingBox> boxes) {
    }

    private static final Map<WardenKind, Known> PLANS = new ConcurrentHashMap<>();
    private static final Object[] LOCKS = new Object[WardenKind.values().length];
    private static final AtomicInteger GENERATION = new AtomicInteger();
    private static volatile Guard guard;

    static {
        for (int i = 0; i < LOCKS.length; i++) {
            LOCKS[i] = new Object();
        }
    }

    private DungeonPlans() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerStartedEvent event) -> {
            ServerLevel overworld = event.getServer().overworld();
            for (WardenKind kind : WardenKind.values()) {
                plan(kind, overworld).ifPresent(plan -> warmUp(kind, plan));
            }
        });
        gameBus.addListener((ServerStoppedEvent event) -> {
            PLANS.clear();
            GENERATION.incrementAndGet();
            guard = null;
        });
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

    /** The plan of {@code kind} at the temple of {@code heights}' spot. Thread-safe. */
    public static Optional<DungeonPlan> plan(WardenKind kind, long seed, HeightContext heights) {
        Known known = PLANS.get(kind);
        if (known != null && known.seed == seed) {
            return known.plan;
        }
        // Not computeIfAbsent: embedding asks the generator for heights and must not block the map for other kinds.
        synchronized (LOCKS[kind.ordinal()]) {
            known = PLANS.get(kind);
            if (known == null || known.seed != seed) {
                known = new Known(seed, blueprint(kind).map(blueprint -> embed(kind, blueprint, seed, heights)));
                PLANS.put(kind, known);
                GENERATION.incrementAndGet();
            }
        }
        return known.plan;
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
     * World boxes round every underground element plus its rock shell, of every dungeon of this seed planned so far:
     * where features must not reach. A dungeon's plan is made with its structure start, before any feature near it.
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
            if (plans.seed == seed && plans.plan.isPresent()) {
                DungeonPlan plan = plans.plan.get();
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
