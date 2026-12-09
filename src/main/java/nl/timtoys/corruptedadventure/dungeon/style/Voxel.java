package nl.timtoys.corruptedadventure.dungeon.style;

import net.minecraft.core.Direction;

/**
 * One block of a dungeon before it has a material: what it is for, its shape, and the way it faces (a stair climbs
 * towards {@code facing}, a pillar runs along its axis). Connections of walls, panes and fences are worked out from the
 * neighbours when it is written.
 */
public record Voxel(Role role, Form form, Direction facing) {
    public static final Voxel AIR = new Voxel(Role.AIR, Form.FULL, Direction.NORTH);
    public static final Voxel KEEP = new Voxel(Role.KEEP, Form.FULL, Direction.NORTH);

    public static Voxel of(Role role) {
        return new Voxel(role, Form.FULL, Direction.NORTH);
    }

    public static Voxel of(Role role, Form form, Direction facing) {
        return new Voxel(role, form, facing);
    }
}
