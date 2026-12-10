package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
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

import java.util.ArrayList;
import java.util.List;

/**
 * The raised platforms round the mist font where its breath does not reach: daises of 3 x 3, {@code height} high, each
 * with a step on the side towards the font. Their own element, so they stand in the free ring round the tower's stair
 * as well. Plan coordinates.
 *
 * @param floor   the y of the font's floor blocks
 * @param centres the middle of each dais, at the floor
 */
public record FontPlatforms(int centreX, int centreZ, int floor, int height, List<BlockPos> centres) implements Module {
    public FontPlatforms {
        centres = List.copyOf(centres);
    }

    @Override
    public BoundingBox bounds() {
        BoundingBox box = null;
        for (BlockPos c : centres) {
            int reach = height + 1;
            BoundingBox one = new BoundingBox(c.getX() - reach, floor + 1, c.getZ() - reach, c.getX() + reach, floor + height,
                    c.getZ() + reach);
            box = box == null ? one : BoundingBox.encapsulatingBoxes(List.of(box, one)).orElseThrow();
        }
        return box;
    }

    public Shape shape() {
        List<Shape> parts = new ArrayList<>();
        for (BlockPos c : centres) {
            parts.add(new Shape.Box(new BoundingBox(c.getX() - 1, floor + 1, c.getZ() - 1, c.getX() + 1, floor + height,
                    c.getZ() + 1)));
        }
        return new Shape.Union(parts);
    }

    /** The walking level on top. */
    public int top() {
        return floor + height + 1;
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        int top = floor + height;
        for (BlockPos p : centres) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    s.fill(p.getX() + dx, floor + 1, p.getZ() + dz, p.getX() + dx, top - 1, p.getZ() + dz,
                            Voxel.of(Role.WALL), 0);
                    s.put(p.getX() + dx, top, p.getZ() + dz, Voxel.of(dx == 0 && dz == 0 ? Role.FLOOR_ACCENT : Role.FLOOR), 0);
                }
            }
            // The steps on the font's side, one per level: the highest in the dais's top layer, against it.
            Direction in = outward(p.getX(), p.getZ()).getOpposite();
            for (int k = 0; k < height; k++) {
                BlockPos step = p.relative(in, 2 + k);
                int y = top - k;
                s.fill(step.getX(), floor + 1, step.getZ(), step.getX(), y - 1, step.getZ(), Voxel.of(Role.STAIR), 0);
                s.put(step.getX(), y, step.getZ(), Voxel.of(Role.STAIR, Form.STAIR, in.getOpposite()), 0);
            }
        }
    }

    private Direction outward(int x, int z) {
        int dx = x - centreX;
        int dz = z - centreZ;
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
