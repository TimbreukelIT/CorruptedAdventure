package nl.timtoys.corruptedadventure.dungeon.style;

/**
 * What a voxel of a dungeon is for; a palette turns it into a block. {@code KEEP} writes nothing: the world's block
 * stays (also what a voxel no element touched reads as).
 */
public enum Role {
    SHELL, WALL, WALL_TRIM, FLOOR, FLOOR_ACCENT, CEILING, PILLAR, ARCH, STAIR, RAIL, LIGHT, LIGHT_HIDDEN,
    RUBBLE, SEDIMENT, GROWTH, CORRUPTION, STRATA, FLUID, MECHANISM, PORT, AIR, KEEP
}
