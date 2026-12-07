package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The natural place of each temple of the running world: a pure function of the seed, the ring layout and the temple
 * design, so worldgen, the arena and (phase 5) the warden compass agree without saved data.
 */
public final class WardenSites {
    private static final Map<WardenKind, SiteSpot> SPOTS = new ConcurrentHashMap<>();

    private WardenSites() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerStoppedEvent event) -> SPOTS.clear());
    }

    /** The column and front of the temple of {@code kind}. Thread-safe. */
    public static SiteSpot spot(WardenKind kind, long seed) {
        SiteSpot known = SPOTS.get(kind);
        if (known == null) {
            // Not computeIfAbsent: a locator may take a while.
            known = kind.temple().locate(new SpotContext(kind, seed, RingLayout.current()));
            SPOTS.put(kind, known);
        }
        return known;
    }

    public static WardenSite site(WardenKind kind, long seed, ChunkGenerator generator, RandomState random,
                                  LevelHeightAccessor heights) {
        SiteSpot spot = spot(kind, seed);
        int y = kind.temple().originY(new HeightContext(spot, generator, random, heights));
        return new WardenSite(new BlockPos(spot.x(), y, spot.z()), spot.facing());
    }

    public static WardenSite site(WardenKind kind, ServerLevel overworld) {
        return site(kind, overworld.getSeed(), overworld.getChunkSource().getGenerator(),
                overworld.getChunkSource().randomState(), overworld);
    }
}
