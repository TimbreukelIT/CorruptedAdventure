package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * Two flights with a landing between them (a stair with a "bordes"): up or down along +Z on the left lane (x < 0),
 * across the landing, and back along -Z on the right lane, a spine wall between the lanes. Frame: the left lane's
 * first step at z 0 with its block at y 0; each flight takes {@code run} steps and half the {@code rise}.
 */
public record SwitchbackStair(Transform at, int width, int run, int rise, int headroom) implements Module {
    public SwitchbackStair {
        if (width < 1 || run < 2 || Math.abs(rise) > 2 * (run - 1) || headroom < 2) {
            throw new IllegalArgumentException("Switchback stair too steep or short: run " + run + " rise " + rise);
        }
    }

    /** The y of the landing's floor block. */
    public int landing() {
        return Math.floorDiv(rise, 2);
    }

    public BoundingBox frame() {
        int half = width + Rooms.WALL;
        return new BoundingBox(-half, Math.min(0, rise), 0, half, Math.max(0, rise) + headroom + 1,
                run + width + Rooms.WALL - 1);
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
        int landing = landing();
        flight(s, -width, -1, 0, landing, 1);
        flight(s, 1, width, landing, rise, -1);
        int top = Math.max(0, rise) + headroom + 1;
        int low = Math.min(0, rise);
        // the spine between the lanes, up to the landing
        s.fill(0, low, 0, 0, top, run - 1, Voxel.of(Role.PILLAR), 0);
        // the landing across both lanes, its outer walls and ceiling
        s.fill(-width, landing, run, width, landing, run + width - 1, Voxel.of(Role.FLOOR), 0);
        s.fill(-width, landing + headroom + 1, run, width, top, run + width - 1, Voxel.of(Role.CEILING), 0);
        s.fill(-width, low, run + width, width, top, run + width + Rooms.WALL - 1, Voxel.of(Role.WALL), 0);
        s.fill(-width, low, run, width, landing - 1, run + width - 1, Voxel.of(Role.STAIR), 0);
        s.put(0, landing + headroom, run + width / 2, Voxel.of(Role.LIGHT));
        for (int side = -1; side <= 1; side += 2) {
            int x0 = side * (width + 1);
            int x1 = side * (width + Rooms.WALL);
            s.fill(x0, low, 0, x1, top, run + width + Rooms.WALL - 1, Voxel.of(Role.WALL), 0);
        }
    }

    /** A flight on the lane from {@code x0} to {@code x1}: away from z 0 when {@code dir} is 1, back to it when -1. */
    private void flight(FrameSink s, int x0, int x1, int from, int to, int dir) {
        int climb = to - from;
        int top = Math.max(0, rise) + headroom + 1;
        for (int i = 0; i < run; i++) {
            int z = dir > 0 ? i : run - 1 - i;
            int y = from + Math.floorDiv(i * climb, run - 1);
            int before = i == 0 ? y : from + Math.floorDiv((i - 1) * climb, run - 1);
            int after = i == run - 1 ? y : from + Math.floorDiv((i + 1) * climb, run - 1);
            Direction forward = dir > 0 ? Direction.SOUTH : Direction.NORTH;
            Voxel tread = y > before ? Voxel.of(Role.STAIR, Form.STAIR, forward)
                    : y > after ? Voxel.of(Role.STAIR, Form.STAIR, forward.getOpposite()) : Voxel.of(Role.STAIR);
            s.fill(x0, y, z, x1, y, z, tread, 0);
            s.fill(x0, Math.min(0, rise), z, x1, y - 1, z, Voxel.of(Role.STAIR), 0);
            s.fill(x0, y + headroom + 1, z, x1, top, z, Voxel.of(Role.CEILING), 0);
        }
    }
}
