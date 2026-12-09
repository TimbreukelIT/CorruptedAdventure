package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.HeightContext;

import java.util.List;
import java.util.Optional;

/**
 * The plan of each dungeon of the running world, a pure function of the seed, the terrain and the blueprint; cached
 * like {@code WardenSites}. Empty for a boundary without a blueprint: then worldgen does not change at all.
 * <p>
 * Contract stub (D1·0): always empty until the engine core (D1) fills it in.
 */
public final class DungeonPlans {
    private DungeonPlans() {
    }

    /** The plan of {@code kind} at the temple of {@code heights}' spot. Thread-safe. */
    public static Optional<DungeonPlan> plan(WardenKind kind, long seed, HeightContext heights) {
        return Optional.empty();
    }

    /** The plan of {@code kind} in this overworld; empty outside a ring world. Server thread. */
    public static Optional<DungeonPlan> plan(WardenKind kind, ServerLevel overworld) {
        return Optional.empty();
    }

    /**
     * World boxes round every underground element plus its rock shell, of every dungeon of this seed: where features
     * must not reach. Thread-safe and cheap after the first call.
     */
    public static List<BoundingBox> guardVolumes(long seed) {
        return List.of();
    }
}
