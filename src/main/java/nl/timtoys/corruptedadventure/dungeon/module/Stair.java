package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;
import nl.timtoys.corruptedadventure.temple.blend.TempleBlend;

/**
 * A straight flight in a tunnel of its own slope: step i (at z i) has its block at {@code floorDiv(i * rise,
 * length - 1)}, so the last one is {@code rise} above the first; at most one block up or down per step. Walls of two
 * layers, a stepped ceiling {@code headroom} blocks over the steps, a light every five steps: a lantern under the ceiling
 * where four blocks are free (whoever steps up needs the third one over the step below), else a torch on the wall, and
 * none in a flight of two high. As the first part of a dungeon it opens to the sky: the land round its mouth (the
 * higher end) is blended into it.
 */
public record Stair(Transform at, int length, int width, int rise, int headroom) implements SurfaceModule {
    private static final int LIGHT_EVERY = 5;
    /** Free blocks over the steps from which a lantern hangs clear of the head of whoever steps up under it. */
    private static final int LANTERN_ROOM = 4;

    public Stair {
        if (width % 2 == 0 || length < 2 || Math.abs(rise) > length - 1 || headroom < 2) {
            throw new IllegalArgumentException("Stair too steep, short or even: " + length + "x" + width + " rise " + rise);
        }
    }

    /** The y of the block of step {@code i}. */
    public int step(int i) {
        return Math.floorDiv(i * rise, length - 1);
    }

    /** The volume it takes out of the rock: walls, steps and ceiling. */
    public Shape shape() {
        return new Shape.Prism(at.apply(BlockPos.ZERO), at.apply(Direction.SOUTH), length, width + 2 * Rooms.WALL,
                headroom + 2, rise);
    }

    public BoundingBox frame() {
        int half = width / 2 + Rooms.WALL;
        return new BoundingBox(-half, Math.min(0, rise), 0, half, Math.max(0, rise) + headroom + 1, length - 1);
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
        int inner = width / 2;
        for (int z = 0; z < length; z++) {
            int y0 = step(z);
            Voxel tread = tread(z);
            for (int x = -inner - Rooms.WALL; x <= inner + Rooms.WALL; x++) {
                if (Math.abs(x) > inner) {
                    s.fill(x, y0, z, x, y0 + headroom + 1, z, Voxel.of(Role.WALL), 0);
                } else {
                    s.put(x, y0, z, tread);
                    s.put(x, y0 + headroom + 1, z, Role.CEILING);
                }
            }
            if (z % LIGHT_EVERY == LIGHT_EVERY / 2) {
                if (headroom >= LANTERN_ROOM) {
                    s.put(0, y0 + headroom, z, Voxel.of(Role.LIGHT));
                } else if (headroom == LANTERN_ROOM - 1) {
                    // Against the wall with air over and under it: the light pass makes that a torch.
                    s.put(inner, y0 + 2, z, Voxel.of(Role.LIGHT));
                }
            }
        }
    }

    private Voxel tread(int z) {
        int y = step(z);
        if (z > 0 && y > step(z - 1)) {
            return Voxel.of(Role.STAIR, Form.STAIR, Direction.SOUTH);
        }
        if (z < length - 1 && y > step(z + 1)) {
            return Voxel.of(Role.STAIR, Form.STAIR, Direction.NORTH);
        }
        return Voxel.of(Role.STAIR);
    }

    /** The mouth: the steps whose ceiling stands above the highest step's floor. */
    @Override
    public Footprint blendFootprint() {
        int half = width / 2 + Rooms.WALL;
        int top = Math.max(step(0), step(length - 1));
        int mouth = 0;
        for (int z = 0; z < length; z++) {
            int i = rise <= 0 ? z : length - 1 - z;
            if (step(i) + headroom + 1 < top) {
                break;
            }
            mouth = z;
        }
        BoundingBox frame = rise <= 0 ? new BoundingBox(-half, 0, 0, half, 0, mouth)
                : new BoundingBox(-half, 0, length - 1 - mouth, half, 0, length - 1);
        BoundingBox box = at.apply(frame);
        return Footprint.box(box.minX(), box.minZ(), box.maxX(), box.maxZ());
    }

    @Override
    public TempleBlend.Edge blendEdge() {
        return TempleBlend.Edge.level(at.apply(0, Math.max(step(0), step(length - 1)) + 1, 0).getY());
    }
}
