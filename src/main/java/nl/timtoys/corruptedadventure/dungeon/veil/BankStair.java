package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.module.Treads;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.Arrays;

/**
 * The bank stair (oevertrap): out of the Veil Gate, a flight cut west up through the slid earth and the bank to the land
 * of ring 2, two up in every three, between retaining walls; where the land lies lower than the steps it runs on a
 * causeway of its own. Plan coordinates.
 *
 * @param startX the first column, just outside the gate; the flight climbs towards -x
 * @param z      the middle of the flight across
 * @param feet   the walking level of every column, from the gate out
 * @param ground the natural land's first free layer of every column (the highest across the flight)
 */
public record BankStair(int startX, int z, int[] feet, int[] ground) implements Module {
    static final int HALF = 1;
    static final int WALL = 2;
    /** Free above the steps where the cut goes through the bank. */
    static final int CLEAR = 4;

    public BankStair {
        feet = feet.clone();
        ground = ground.clone();
    }

    public int length() {
        return feet.length;
    }

    public int x(int i) {
        return startX - i;
    }

    public int top() {
        return feet[feet.length - 1];
    }

    @Override
    public BoundingBox bounds() {
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < feet.length; i++) {
            low = Math.min(low, Math.min(feet[i] - 2, ground[i] - 1));
            high = Math.max(high, Math.max(feet[i] + CLEAR, ground[i] + 1));
        }
        return new BoundingBox(x(feet.length - 1), low, z - HALF - WALL, startX, high, z + HALF + WALL);
    }

    public Shape shape() {
        BoundingBox b = bounds();
        return new Shape.Box(new BoundingBox(b.minX(), b.minY(), z - HALF, b.maxX(), b.maxY(), z + HALF));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        BoundingBox box = s.clip(bounds());
        if (box == null) {
            return;
        }
        BoundingBox b = bounds();
        for (int i = 0; i < feet.length; i++) {
            int x = x(i);
            if (x < box.minX() || x > box.maxX()) {
                continue;
            }
            int f = feet[i];
            int g = ground[i];
            // Out of the gate at its own level: the first column is never a step.
            Voxel tread = Treads.at(i == 0 ? f : feet[i - 1], f, i + 1 < feet.length ? feet[i + 1] : f, Direction.WEST,
                    Voxel.of(Role.FLOOR));
            int wallTop = Math.max(Math.min(g - 1, f + 2), f);
            for (int across = -HALF - WALL; across <= HALF + WALL; across++) {
                int zz = z + across;
                boolean wall = Math.abs(across) > HALF;
                // Under it all: a causeway down to the land, or the stair's own bed.
                s.fill(x, Math.min(g - 1, f - 2), zz, x, f - 2, zz, Voxel.of(wall ? Role.WALL : Role.STAIR), 0);
                if (wall) {
                    s.fill(x, f - 1, zz, x, wallTop, zz, Voxel.of(Role.WALL), 0);
                    s.put(x, wallTop + 1, zz, Voxel.of(Role.WALL_TRIM, Form.SLAB, Direction.UP), 0);
                } else {
                    s.put(x, f - 1, zz, tread);
                    s.fill(x, f, zz, x, b.maxY(), zz, Voxel.AIR, 0);
                }
            }
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BankStair other && startX == other.startX && z == other.z && Arrays.equals(feet, other.feet)
                && Arrays.equals(ground, other.ground);
    }

    @Override
    public int hashCode() {
        return 31 * (31 * (31 * startX + z) + Arrays.hashCode(feet)) + Arrays.hashCode(ground);
    }

    @Override
    public String toString() {
        return "BankStair[" + startX + ", " + z + ", feet " + Arrays.toString(feet) + ", ground " + Arrays.toString(ground) + "]";
    }
}
