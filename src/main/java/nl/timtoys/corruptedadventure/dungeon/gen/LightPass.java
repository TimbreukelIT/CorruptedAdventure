package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * Gives every light something to hold on to: it hangs from a full block above, stands on one below, or hangs on a wall
 * beside it (facing away from it); with none of these it becomes a hidden light, so no lantern ever floats.
 */
final class LightPass implements Pass {
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        BoundingBox area = b.area();
        for (int y = area.minY(); y <= area.maxY(); y++) {
            for (int z = area.minZ(); z <= area.maxZ(); z++) {
                for (int x = area.minX(); x <= area.maxX(); x++) {
                    Voxel v = b.get(x, y, z);
                    if (v.role() == Role.LIGHT) {
                        b.replace(x, y, z, resolve(b, x, y, z, v));
                    }
                }
            }
        }
    }

    static Voxel resolve(RoleBuffer b, int x, int y, int z, Voxel light) {
        if (b.get(x, y + 1, z).isFullSolid()) {
            return light.with(Direction.DOWN);
        }
        if (b.get(x, y - 1, z).isFullSolid()) {
            return light.with(Direction.UP);
        }
        for (Direction side : SIDES) {
            if (b.get(x - side.getStepX(), y, z - side.getStepZ()).isFullSolid()) {
                return light.with(side);
            }
        }
        return Voxel.of(Role.LIGHT_HIDDEN);
    }
}
