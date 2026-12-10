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
 * The mist font (mistbron): a round hall under a flat ceiling, the winding stair of the tower's foot standing free in its
 * middle round the font's well, rings in the floor, pilasters and a cornice round the wall. The ceiling stays open over
 * {@code open} (the tower's stair goes on up there). The platforms are {@link FontPlatforms}. Plan coordinates.
 *
 * @param floor   the y of the floor blocks
 * @param ceiling the highest free layer
 */
public record MistFont(int centreX, int centreZ, double radius, int floor, int ceiling, double open) implements Module {
    static final int WALL = 2;

    @Override
    public BoundingBox bounds() {
        int r = (int) Math.ceil(radius) + WALL;
        return new BoundingBox(centreX - r, floor, centreZ - r, centreX + r, ceiling + 2, centreZ + r);
    }

    public Shape shape() {
        return new Shape.Cylinder(centreX, centreZ, radius + WALL + 0.5, floor, ceiling + 2);
    }

    public double distance(int x, int z) {
        int dx = x - centreX;
        int dz = z - centreZ;
        return Math.sqrt(dx * dx + dz * dz);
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
                double d = distance(x, z);
                if (d > radius + WALL + 0.5) {
                    continue;
                }
                if (d > radius + 0.5) {
                    wall(s, x, z, d);
                    continue;
                }
                boolean ring = Math.abs(d - radius) < 0.6 || Math.abs(d - 5.0) < 0.5;
                s.put(x, floor, z, ring ? Role.FLOOR_ACCENT : Role.FLOOR);
                if (d > open) {
                    s.put(x, ceiling + 1, z, Role.CEILING);
                    s.put(x, ceiling + 2, z, Role.CEILING);
                } else if (d > open - 1.0) {
                    // The rim of the opening the stair goes up through.
                    s.put(x, ceiling + 1, z, Role.ARCH);
                }
                if (d > radius - 0.5) {
                    s.put(x, ceiling, z, Role.WALL_TRIM, Form.STAIR_TOP, outward(x, z));
                }
            }
        }
    }

    private void wall(FrameSink s, int x, int z, double d) {
        s.fill(x, floor, z, x, ceiling + 2, z, Voxel.of(Role.WALL), 0);
        if (d <= radius + 1.5) {
            // Pilasters every eighth of the round.
            double angle = Math.toDegrees(Math.atan2(x - centreX, -(z - centreZ)));
            double off = Math.abs(((angle % 45.0) + 45.0) % 45.0 - 22.5);
            if (off > 19.0) {
                s.fill(x, floor + 1, z, x, ceiling, z, Voxel.of(Role.PILLAR), 0);
            }
        }
    }

    /** The horizontal side pointing away from the centre. */
    Direction outward(int x, int z) {
        int dx = x - centreX;
        int dz = z - centreZ;
        if (Math.abs(dx) >= Math.abs(dz)) {
            return dx >= 0 ? Direction.EAST : Direction.WEST;
        }
        return dz >= 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
