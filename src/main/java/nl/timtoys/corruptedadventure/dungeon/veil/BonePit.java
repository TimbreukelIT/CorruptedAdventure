package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * The ossuary's bone pit: a floor that holds until someone stands on it (the {@code crumble} mechanism), the pit under
 * it, and steps up out of it on the +x side so whoever fell climbs back to the floor. Plan coordinates.
 *
 * @param floor the blocks that give way
 * @param pit   the free room under them (minY the pit's walking level)
 */
public record BonePit(BoundingBox floor, BoundingBox pit) implements Module {
    @Override
    public BoundingBox bounds() {
        return new BoundingBox(pit.minX() - 1, pit.minY() - 1, pit.minZ() - 1, pit.maxX() + 1, floor.maxY(), pit.maxZ() + 1);
    }

    public Shape shape() {
        return new Shape.Box(new BoundingBox(pit.minX(), pit.minY() - 1, pit.minZ(), pit.maxX(), floor.maxY(), pit.maxZ()));
    }

    /** How many levels the pit lies under the floor's walking level. */
    public int depth() {
        return floor.maxY() + 1 - pit.minY();
    }

    /**
     * The walking level of the step at column {@code x}, or the pit's floor where there is none: one up per column to
     * the floor's own level just past the pit's +x side, where the top step lies in the floor's layer.
     */
    public int feet(int x) {
        int up = x - (pit.maxX() - (depth() - 2));
        return up < 0 ? pit.minY() : Math.min(pit.minY() + depth(), pit.minY() + 1 + up);
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        BoundingBox box = s.clip(bounds());
        if (box == null) {
            return;
        }
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                boolean inside = x >= pit.minX() && x <= pit.maxX() && z >= pit.minZ() && z <= pit.maxZ();
                if (!inside) {
                    s.fill(x, pit.minY() - 1, z, x, floor.maxY() - 1, z, Voxel.of(Role.WALL), 0);
                    if (x == pit.maxX() + 1 && z >= pit.minZ() && z <= pit.maxZ()) {
                        // The top step, cut into the rim in the floor's own layer.
                        s.put(x, floor.maxY(), z, Role.STAIR, Form.STAIR, Direction.EAST);
                    }
                    continue;
                }
                int f = feet(x);
                s.fill(x, pit.minY() - 1, z, x, f - 1, z, Voxel.of(Role.STAIR), 0);
                if (f > pit.minY()) {
                    s.put(x, f - 1, z, Role.STAIR, Form.STAIR, Direction.EAST);
                } else {
                    s.put(x, f - 1, z, Role.FLOOR);
                }
                s.put(x, floor.maxY(), z, Role.FLOOR);
            }
        }
    }
}
