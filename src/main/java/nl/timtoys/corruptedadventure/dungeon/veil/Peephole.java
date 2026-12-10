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

import java.util.List;

/**
 * A recess beside a flight going east, with a grate in its floor over a shaft straight down through the ceiling of the
 * hall below: the first look at the mist font, long before the way leads there. Plan coordinates.
 *
 * @param foot   the recess's walking level at the flight's wall
 * @param depth  how far the recess goes east from {@code foot}
 * @param bottom the lowest layer the shaft opens (the hall's ceiling)
 */
public record Peephole(BlockPos foot, int depth, int bottom) implements Module {
    public BlockPos grate() {
        return new BlockPos(foot.getX() + depth - 1, foot.getY() - 1, foot.getZ());
    }

    @Override
    public BoundingBox bounds() {
        return new BoundingBox(foot.getX(), bottom, foot.getZ() - 1, foot.getX() + depth, foot.getY() + 3, foot.getZ() + 1);
    }

    public Shape shape() {
        BlockPos g = grate();
        return new Shape.Union(List.of(
                new Shape.Box(new BoundingBox(foot.getX(), foot.getY(), foot.getZ(), g.getX(), foot.getY() + 2, foot.getZ())),
                new Shape.Box(new BoundingBox(g.getX(), bottom, g.getZ(), g.getX(), g.getY() - 1, g.getZ()))));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        BlockPos g = grate();
        int y = foot.getY();
        for (int x = foot.getX(); x <= foot.getX() + depth; x++) {
            boolean end = x == foot.getX() + depth;
            for (int z = foot.getZ() - 1; z <= foot.getZ() + 1; z++) {
                boolean side = z != foot.getZ();
                for (int h = y - 1; h <= y + 3; h++) {
                    if (end || side || h == y + 3) {
                        s.put(x, h, z, Voxel.of(h == y + 3 && !end && !side ? Role.ARCH : Role.WALL), 3);
                    } else if (h == y - 1) {
                        s.put(x, h, z, x == g.getX() ? Voxel.of(Role.RAIL, Form.PANE, Direction.UP) : Voxel.of(Role.FLOOR_ACCENT), 3);
                    } else {
                        s.put(x, h, z, Voxel.AIR, 3);
                    }
                }
            }
        }
        s.fill(g.getX(), bottom, g.getZ(), g.getX(), g.getY() - 1, g.getZ(), Voxel.AIR, 3);
    }
}
