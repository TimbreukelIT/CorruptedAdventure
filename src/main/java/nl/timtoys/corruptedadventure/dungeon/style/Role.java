package nl.timtoys.corruptedadventure.dungeon.style;

/**
 * What a voxel of a dungeon is for; a palette turns it into a block. {@code KEEP} writes nothing: the world's block
 * stays (also what a voxel no element touched reads as).
 */
public enum Role {
    SHELL, WALL, WALL_TRIM, FLOOR, FLOOR_ACCENT, CEILING, PILLAR, ARCH, STAIR, RAIL, LIGHT, LIGHT_HIDDEN,
    RUBBLE, SEDIMENT, GROWTH, CORRUPTION, STRATA, FLUID, MECHANISM, PORT, AIR, KEEP;

    /** Built of stone in its full form: carries, seals and connects. */
    public boolean solid() {
        return switch (this) {
            case SHELL, WALL, WALL_TRIM, FLOOR, FLOOR_ACCENT, CEILING, PILLAR, ARCH, STAIR, RUBBLE, SEDIMENT, CORRUPTION,
                 STRATA -> true;
            default -> false;
        };
    }

    /** Nothing to stand on or bump into: air, openings and what light or growth hangs in them. */
    public boolean open() {
        return switch (this) {
            case AIR, PORT, LIGHT, LIGHT_HIDDEN, GROWTH -> true;
            default -> false;
        };
    }
}
