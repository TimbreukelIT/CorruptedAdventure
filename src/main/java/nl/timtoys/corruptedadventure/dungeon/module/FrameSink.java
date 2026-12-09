package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.jetbrains.annotations.Nullable;

/**
 * A module's own frame on a sink: coordinates and facings go through the transform, the element's priority is added,
 * and what falls outside the area being drawn is skipped before any work. Allocates nothing per voxel.
 */
public final class FrameSink {
    private final RoleBuffer.Sink sink;
    private final int priority;
    private final BoundingBox clip;
    private final int ox;
    private final int oy;
    private final int oz;
    // plan x = ox + xx * x + xz * z, plan z = oz + zx * x + zz * z
    private final int xx;
    private final int xz;
    private final int zx;
    private final int zz;
    private final Direction[] facings = new Direction[6];

    public FrameSink(RoleBuffer.Sink sink, Transform at, ModuleContext ctx) {
        this.sink = sink;
        this.priority = ctx.priority();
        this.clip = at.invert(ctx.area());
        BlockPos origin = at.apply(0, 0, 0);
        BlockPos alongX = at.apply(1, 0, 0).subtract(origin);
        BlockPos alongZ = at.apply(0, 0, 1).subtract(origin);
        this.ox = origin.getX();
        this.oy = origin.getY();
        this.oz = origin.getZ();
        this.xx = alongX.getX();
        this.zx = alongX.getZ();
        this.xz = alongZ.getX();
        this.zz = alongZ.getZ();
        for (Direction direction : Direction.values()) {
            facings[direction.ordinal()] = at.apply(direction);
        }
    }

    /** The part of a frame box that is being drawn now, or null when none is. */
    @Nullable
    public BoundingBox clip(BoundingBox frame) {
        if (!frame.intersects(clip)) {
            return null;
        }
        return new BoundingBox(Math.max(frame.minX(), clip.minX()), Math.max(frame.minY(), clip.minY()),
                Math.max(frame.minZ(), clip.minZ()), Math.min(frame.maxX(), clip.maxX()),
                Math.min(frame.maxY(), clip.maxY()), Math.min(frame.maxZ(), clip.maxZ()));
    }

    public boolean visible(int x, int y, int z) {
        return clip.isInside(x, y, z);
    }

    public void put(int x, int y, int z, Voxel v) {
        put(x, y, z, v, 0);
    }

    /** With {@code bonus} on top of the element's priority, to win over its own or a neighbour's voxels. */
    public void put(int x, int y, int z, Voxel v, int bonus) {
        if (clip.isInside(x, y, z)) {
            sink.put(ox + xx * x + xz * z, oy + y, oz + zx * x + zz * z, v.with(facings[v.facing().ordinal()]),
                    priority + bonus);
        }
    }

    public void put(int x, int y, int z, Role role) {
        put(x, y, z, Voxel.of(role), 0);
    }

    /** {@code facing} in the frame (a stair climbing towards the frame's +Z faces SOUTH). */
    public void put(int x, int y, int z, Role role, Form form, Direction facing) {
        put(x, y, z, Voxel.of(role, form, facing), 0);
    }

    /** The voxel there now, its facing in the plan's frame. */
    public Voxel get(int x, int y, int z) {
        return sink.get(ox + xx * x + xz * z, oy + y, oz + zx * x + zz * z);
    }

    /** Fills a frame box with one voxel: x and z corners in any order, nothing when {@code y1 < y0}. */
    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, Voxel v, int bonus) {
        if (y1 < y0) {
            return;
        }
        BoundingBox box = clip(new BoundingBox(Math.min(x0, x1), y0, Math.min(z0, z1),
                Math.max(x0, x1), y1, Math.max(z0, z1)));
        if (box == null) {
            return;
        }
        for (int y = box.minY(); y <= box.maxY(); y++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                for (int x = box.minX(); x <= box.maxX(); x++) {
                    put(x, y, z, v, bonus);
                }
            }
        }
    }
}
