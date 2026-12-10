package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * A doorway through whatever walls it crosses: a threshold, the opening (it wins over the walls round it), a frame of
 * jambs and lintel standing one block proud of both faces, and if {@code closed} a grille of mechanism blocks in the
 * middle (the runtime opens it). Frame: through the wall along +Z from z 0 to {@code depth} - 1 (the wall's thickness
 * plus one on each side), the clear opening {@code width} (odd) by {@code height} round x 0, the threshold at y 0.
 */
public record GateOpening(Transform at, int width, int height, int depth, boolean closed) implements Module {
    private static final int OPENING = 1;
    private static final int GRILLE = 2;

    public GateOpening {
        if (width % 2 == 0 || height < 2 || depth < 3) {
            throw new IllegalArgumentException("Gate opening even or too small: " + width + "x" + height + "x" + depth);
        }
    }

    /** What it takes out of the walls: the opening with its threshold. */
    public Shape shape() {
        return new Shape.Box(at.apply(new BoundingBox(-width / 2, 0, 0, width / 2, height, depth - 1)));
    }

    /** The grille's blocks: the box of its mechanism. */
    public BoundingBox grille() {
        return at.apply(new BoundingBox(-width / 2, 1, depth / 2, width / 2, height, depth / 2));
    }

    public BoundingBox frame() {
        return new BoundingBox(-width / 2 - 1, 0, 0, width / 2 + 1, height + 1, depth - 1);
    }

    @Override
    public BoundingBox bounds() {
        return at.apply(frame());
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, at, ctx);
        if (s.clip(frame()) == null) {
            return;
        }
        int half = width / 2;
        s.fill(-half, 0, 0, half, 0, depth - 1, Voxel.of(Role.FLOOR_ACCENT), OPENING);
        s.fill(-half, 1, 0, half, height, depth - 1, Voxel.AIR, OPENING);
        for (int z : new int[]{0, depth - 1}) {
            s.fill(-half - 1, 1, z, -half - 1, height, z, Voxel.of(Role.ARCH), OPENING);
            s.fill(half + 1, 1, z, half + 1, height, z, Voxel.of(Role.ARCH), OPENING);
            s.fill(-half - 1, height + 1, z, half + 1, height + 1, z, Voxel.of(Role.ARCH), OPENING);
            s.put(-half, height, z, Voxel.of(Role.ARCH, Form.STAIR_TOP, Direction.WEST), OPENING);
            s.put(half, height, z, Voxel.of(Role.ARCH, Form.STAIR_TOP, Direction.EAST), OPENING);
        }
        if (closed) {
            s.fill(-half, 1, depth / 2, half, height, depth / 2, Voxel.of(Role.MECHANISM, Form.PANE, Direction.UP), GRILLE);
        }
    }
}
