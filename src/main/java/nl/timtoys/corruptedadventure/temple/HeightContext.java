package nl.timtoys.corruptedadventure.temple;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;

/** The natural terrain (before features and structures) round a spot. */
public record HeightContext(SiteSpot spot, ChunkGenerator generator, RandomState random, LevelHeightAccessor heights) {
    /** The first free y above ground or water. */
    public int surface(int x, int z) {
        return generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights, random);
    }

    /** The first free y above the ground, under water too. */
    public int floor(int x, int z) {
        return generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, heights, random);
    }
}
