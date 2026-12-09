package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.temple.TempleTreeClearance;
import nl.timtoys.corruptedadventure.worldgen.chunk.RingChunkGenerator;

/**
 * No worldgen feature starts in or near a dungeon's underground: the dungeon is built in its own chunk after that chunk's
 * caves, aquifers and features, and its rock shell covers those, but a neighbouring chunk decorated later still writes
 * lakes, springs, geodes or dripstone into it. Called for every feature of the world ({@code DungeonFeatureGuardMixin}),
 * so a position away from every dungeon is answered without allocation by one box comparison or one table lookup
 * ({@link GuardIndex}). Trees are left to {@link TempleTreeClearance}.
 */
public final class DungeonFeatureGuard {
    /** The guard of the running world; rebuilt for another seed, dropped when the server stops. */
    private static volatile GuardIndex index;

    private DungeonFeatureGuard() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerStoppedEvent event) -> index = null);
    }

    public static boolean blocks(ConfiguredFeature<?, ?> feature, WorldGenLevel level, ChunkGenerator generator, BlockPos origin) {
        if (!(level instanceof WorldGenRegion) || !(generator instanceof RingChunkGenerator ring)
                || ring.dimension() != Level.OVERWORLD) {
            return false;
        }
        return blocks(index(level.getSeed()), feature, origin);
    }

    static boolean blocks(GuardIndex guard, ConfiguredFeature<?, ?> feature, BlockPos origin) {
        return guard.contains(origin.getX(), origin.getY(), origin.getZ())
                && !TempleTreeClearance.isTree(feature.feature(), feature.config());
    }

    /**
     * The guard of this seed. Without a lock: two threads that build it at once build the same one, and
     * {@link DungeonPlans#guardVolumes} is thread-safe.
     */
    static GuardIndex index(long seed) {
        GuardIndex known = index;
        if (known == null || known.seed != seed) {
            known = new GuardIndex(seed, GuardVolumes.grown(DungeonPlans.guardVolumes(seed),
                    GuardVolumes.MARGIN, GuardVolumes.MARGIN_Y));
            index = known;
        }
        return known;
    }
}
