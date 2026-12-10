package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * A winding stair in a round tower of rock, going down clockwise (seen from above): step k has its block at y -k, a
 * turn has {@code perTurn} steps of equal angle, step 0 is centred on the frame's -Z (north), so step
 * {@code perTurn / 4} lies east. Round a newel pillar, or round an open well with a rail on the inner edge (a fall
 * there lands {@code pit} blocks below the last step). Frame: the centre column at x 0, z 0; the top step's block at
 * y 0, a flat ceiling {@code headroom} above it.
 */
public record SpiralStair(Transform at, int radius, int steps, int perTurn, int headroom, boolean well, int pit)
        implements Module {
    private static final double NEWEL = 1.5;

    public SpiralStair {
        if (radius < 5 || steps < 2 || perTurn < 8 || headroom < 3 || (well && pit < 1)) {
            throw new IllegalArgumentException("Spiral stair too small: r " + radius + ", " + steps + " steps");
        }
    }

    public int bottom() {
        return -(steps - 1) - (well ? pit : 0) - 1;
    }

    public Shape shape() {
        BlockPos centre = at.apply(BlockPos.ZERO);
        return new Shape.Cylinder(centre.getX(), centre.getZ(), radius + 0.5, centre.getY() + bottom(),
                centre.getY() + headroom + 1);
    }

    public BoundingBox frame() {
        return new BoundingBox(-radius, bottom(), -radius, radius, headroom + 1, radius);
    }

    @Override
    public BoundingBox bounds() {
        return at.apply(frame());
    }

    /** The step of a column from 0 to perTurn - 1, or -1 for the newel or well, the walls and outside. */
    public int bucket(int x, int z) {
        double d = Math.sqrt(x * x + z * z);
        if (d <= NEWEL || d > radius - 1.5) {
            return -1;
        }
        double turn = (Math.atan2(x, -z) / (2.0 * Math.PI) + 1.0 + 0.5 / perTurn) % 1.0;
        return Math.min(perTurn - 1, (int) Math.floor(turn * perTurn));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, at, ctx);
        BoundingBox box = s.clip(frame());
        if (box == null) {
            return;
        }
        int bottom = bottom();
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius + 0.5) {
                    continue;
                }
                if (d > radius - 1.5) {
                    s.fill(x, bottom, z, x, headroom + 1, z, Voxel.of(Role.WALL), 0);
                } else if (d <= NEWEL) {
                    if (well) {
                        s.put(x, bottom, z, Role.FLOOR);
                        s.put(x, headroom + 1, z, Role.CEILING);
                    } else {
                        s.fill(x, bottom, z, x, headroom + 1, z, Voxel.of(Role.PILLAR), 0);
                    }
                } else {
                    steps(s, x, z, d, bottom);
                }
            }
        }
    }

    private void steps(FrameSink s, int x, int z, double d, int bottom) {
        int bucket = bucket(x, z);
        Voxel tread = Voxel.of(Role.STAIR, Form.STAIR, ascent(x, z));
        int lowest = 1;
        for (int k = bucket; k < steps; k += perTurn) {
            s.put(x, -k, z, tread);
            if (well && d <= NEWEL + 1.0) {
                s.put(x, -k + 1, z, Role.RAIL, Form.WALL, Direction.UP);
            }
            lowest = -k;
        }
        if (lowest == 1) {
            s.put(x, 0, z, Role.FLOOR);
            lowest = 0;
        }
        s.fill(x, bottom, z, x, lowest - 1, z, Voxel.of(Role.STAIR), 0);
        s.put(x, headroom + 1, z, Role.CEILING);
        if (bucket % (perTurn / 4) == 0 && d > radius - 2.5) {
            for (int k = bucket; k < steps; k += perTurn) {
                s.put(x, -k + headroom, z, Voxel.of(Role.LIGHT));
            }
        }
    }

    /** Up the stair is counter-clockwise: the nearest side to the tangent there. */
    private static Direction ascent(int x, int z) {
        double angle = Math.atan2(x, -z);
        double dx = -Math.cos(angle);
        double dz = -Math.sin(angle);
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST)
                : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }
}
