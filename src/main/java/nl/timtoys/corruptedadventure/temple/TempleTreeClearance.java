package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.HugeMushroomFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import nl.timtoys.corruptedadventure.temple.blend.BlendNoise;
import nl.timtoys.corruptedadventure.worldgen.chunk.RingChunkGenerator;
import nl.timtoys.corruptedadventure.worldgen.feature.AncientSwampTreeConfiguration;
import nl.timtoys.corruptedadventure.worldgen.feature.DeadTreeConfiguration;
import nl.timtoys.corruptedadventure.worldgen.feature.FallenTreeConfiguration;
import nl.timtoys.corruptedadventure.worldgen.feature.GiantFungusConfiguration;
import nl.timtoys.corruptedadventure.worldgen.feature.InvertedTreeFeature;
import nl.timtoys.corruptedadventure.worldgen.feature.MirroredTreesFeature;

/** Which worldgen features count as trees and are left out round the seal warden temples. */
public final class TempleTreeClearance {
    /** A living tree stands off this far at least and at most, by noise: no clean circle round a temple. */
    private static final int NEAR = 3;
    private static final int FAR = 11;

    private TempleTreeClearance() {
    }

    public static boolean blocks(ConfiguredFeature<?, ?> feature, WorldGenLevel level, ChunkGenerator generator, BlockPos pos) {
        if (!isTree(feature.feature(), feature.config())
                || !(generator instanceof RingChunkGenerator ring) || ring.dimension() != Level.OVERWORLD) {
            return false;
        }
        // Dead and fallen wood comes right up to the walls.
        int margin = isDead(feature.config()) ? 0
                : NEAR + (int) (new BlendNoise(level.getSeed()).at(pos.getX(), pos.getZ(), 11.0, 40) * (FAR - NEAR + 1));
        return WardenSites.keptClear(level.getSeed(), pos.getX(), pos.getZ(), margin);
    }

    static boolean isDead(FeatureConfiguration config) {
        return config instanceof DeadTreeConfiguration || config instanceof FallenTreeConfiguration;
    }

    public static boolean isTree(Feature<?> feature, FeatureConfiguration config) {
        return config instanceof TreeConfiguration || config instanceof HugeMushroomFeatureConfiguration
                || config instanceof AncientSwampTreeConfiguration || config instanceof DeadTreeConfiguration
                || config instanceof FallenTreeConfiguration || config instanceof GiantFungusConfiguration
                || feature instanceof InvertedTreeFeature || feature instanceof MirroredTreesFeature;
    }
}
