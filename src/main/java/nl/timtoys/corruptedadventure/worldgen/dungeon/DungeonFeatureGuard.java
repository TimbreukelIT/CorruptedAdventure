package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.temple.TempleTreeClearance;
import nl.timtoys.corruptedadventure.worldgen.chunk.RingChunkGenerator;

import java.util.List;

/**
 * No worldgen feature starts in or near a dungeon's underground: the dungeon is built in its own chunk after that chunk's
 * caves, aquifers and features, and its rock shell covers those, but a neighbouring chunk decorated later still writes
 * lakes, springs, geodes or dripstone into it. Called for every feature of the world ({@code DungeonFeatureGuardMixin}),
 * so a position away from every dungeon is answered without allocation by one box comparison or one table lookup
 * ({@link GuardIndex}). Trees are left to {@link TempleTreeClearance}. A feature near a dungeon whose plan is still being
 * made (spawn and forced chunks while the world loads) waits for that plan first, so the answer never depends on timing.
 */
public final class DungeonFeatureGuard {
    /** The index of the volumes it was built from; a new list (another seed, one more dungeon planned) builds anew. */
    private record Built(List<BoundingBox> volumes, GuardIndex index) {
    }

    private static volatile Built built;

    private DungeonFeatureGuard() {
    }

    public static boolean blocks(ConfiguredFeature<?, ?> feature, WorldGenLevel level, ChunkGenerator generator, BlockPos origin) {
        if (!(level instanceof WorldGenRegion) || !(generator instanceof RingChunkGenerator ring)
                || ring.dimension() != Level.OVERWORLD) {
            return false;
        }
        long seed = level.getSeed();
        DungeonPlans.awaitNear(seed, origin.getX(), origin.getZ(), GuardVolumes.MARGIN);
        return blocks(index(DungeonPlans.guardVolumes(seed)), feature, origin);
    }

    static boolean blocks(GuardIndex guard, ConfiguredFeature<?, ?> feature, BlockPos origin) {
        return guard.contains(origin.getX(), origin.getY(), origin.getZ())
                && !TempleTreeClearance.isTree(feature.feature(), feature.config());
    }

    /**
     * The index of these volumes. {@link DungeonPlans#guardVolumes} hands out the same list until a dungeon is planned
     * or the seed changes, so comparing the list is enough. Without a lock: two threads that build at once build the
     * same index.
     */
    static GuardIndex index(List<BoundingBox> volumes) {
        Built known = built;
        if (known == null || known.volumes != volumes) {
            known = new Built(volumes, new GuardIndex(GuardVolumes.grown(volumes, GuardVolumes.MARGIN, GuardVolumes.MARGIN_Y)));
            built = known;
        }
        return known.index;
    }
}
