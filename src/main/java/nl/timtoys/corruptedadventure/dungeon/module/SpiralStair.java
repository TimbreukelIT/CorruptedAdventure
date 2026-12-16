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
 * A winding stair in a round tower of rock, going down clockwise seen from above (a mirrored transform turns it). A turn
 * is cut into {@code perTurn} wedges of equal angle round the centre column, wedge 0 centred on the frame's -Z (north),
 * wedge {@code perTurn / 4} east; step j lies in wedge {@code (first + j) mod perTurn}, so {@code first} turns where the
 * stair starts and ends. Frame: the top floor's blocks at y 0 (walking level 1), the bottom floor's at y {@code -rise}.
 * <ul>
 *   <li>{@link Tread#SLAB}: half a block per step, a bottom slab and a full block in turn, each step one block thick
 *   (a top slab under a bottom slab), so the underside winds down as smoothly as the top; {@code 2 rise - 1} steps.
 *   A slab has no way to face, so it fits a round wedge, and no neighbour is more than half a block off.</li>
 *   <li>{@link Tread#STAIR}: a stair block per step, all of a wedge facing up the stair along the wedge's middle (no
 *   corners, no turned blocks within a step); {@code rise} steps.</li>
 * </ul>
 * The top step lies in the top floor's layer and the last one just above the bottom floor (a flight's rule: no full
 * block to climb at either end). The last {@code landing} wedges before step 0 are the top floor; the first
 * {@code landing} wedges after the last step stay free down to the bottom floor (the way out); the other steps of the
 * last turn stand on masonry. Round a {@link Core#NEWEL} pillar, or round an open {@link Core#WELL} {@code pit} deeper
 * than the bottom floor with a parapet on a ring of its own (a kerb with a wall on it, never on a step). Free under
 * every step: a turn's rise less one block; above the top steps {@code headroom} under a flat ceiling.
 */
public record SpiralStair(Transform at, int radius, int rise, int perTurn, int first, int headroom, Tread tread, Core core,
                          int pit, int landing) implements Module {
    public enum Tread { SLAB, STAIR }

    public enum Core { NEWEL, WELL }

    /** The newel, or the well: the columns this close to the centre. */
    private static final double CORE = 1.5;
    /** Round a well, the ring out to here carries the parapet. */
    private static final double PARAPET = 2.5;

    public SpiralStair {
        int inner = core == Core.WELL ? 3 : 2;
        // Of slabs a turn climbs perTurn / 2: below 12 the light over a step would stand in the step a turn above.
        int least = tread == Tread.SLAB ? 12 : 8;
        if (radius - 2 < inner || rise < 2 || perTurn < least || headroom < 3 || landing < 1
                || landing > perTurn / 2 || first < 0 || first >= perTurn || (core == Core.WELL) != (pit > 0)) {
            throw new IllegalArgumentException("Spiral stair too small or steep: r " + radius + ", rise " + rise + ", "
                    + perTurn + " per turn, " + tread + " round a " + core);
        }
    }

    /** The number of steps. */
    public int count() {
        return tread == Tread.SLAB ? 2 * rise - 1 : rise;
    }

    /** The y of the lowest layer: the bottom floor, or the well's floor. */
    public int bottom() {
        return -rise - (core == Core.WELL ? pit : 0);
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

    /** The wedge of a column from 0 to perTurn - 1, or -1 for the newel or well and from the wall out. */
    public int bucket(int x, int z) {
        double d = Math.sqrt(x * x + z * z);
        if (d <= CORE || d > radius - 1.5) {
            return -1;
        }
        double turn = (Math.atan2(x, -z) / (2.0 * Math.PI) + 1.0 + 0.5 / perTurn) % 1.0;
        return Math.min(perTurn - 1, (int) Math.floor(turn * perTurn));
    }

    /** The walking level of step {@code j} in half blocks of the frame (below 0 the top floor, from {@link #count()} the bottom floor). */
    public int halves(int j) {
        if (j < 0) {
            return 2;
        }
        if (j >= count()) {
            return 2 - 2 * rise;
        }
        return tread == Tread.SLAB ? 1 - j : 2 - 2 * j;
    }

    /** The frame's way up the stair in wedge {@code w}: the side nearest to the turn's tangent at the wedge's middle. */
    public Direction ascent(int w) {
        double angle = 2.0 * Math.PI * w / perTurn;
        double dx = -Math.cos(angle);
        double dz = -Math.sin(angle);
        return Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? Direction.EAST : Direction.WEST)
                : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    /** The wedge of the way out at the bottom: the first after the last step. */
    public int exitWedge() {
        return Math.floorMod(first + count(), perTurn);
    }

    /** The frame direction from the centre towards the middle of wedge {@code w}, as a unit vector (x, z). */
    public double[] towards(double w) {
        double angle = 2.0 * Math.PI * w / perTurn;
        return new double[]{Math.sin(angle), -Math.cos(angle)};
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, at, ctx);
        BoundingBox box = s.clip(frame());
        if (box == null) {
            return;
        }
        int bottom = bottom();
        int ceiling = headroom + 1;
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z <= box.maxZ(); z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d > radius + 0.5) {
                    continue;
                }
                if (d > radius - 1.5) {
                    s.fill(x, bottom, z, x, ceiling, z, Voxel.of(Role.WALL), 0);
                    continue;
                }
                s.put(x, ceiling, z, Role.CEILING);
                if (d <= CORE) {
                    if (core == Core.WELL) {
                        s.put(x, bottom, z, Role.FLOOR);
                    } else {
                        s.fill(x, -rise, z, x, ceiling - 1, z, Voxel.of(Role.PILLAR), 0);
                    }
                    continue;
                }
                s.put(x, -rise, z, Role.FLOOR);
                // Round a well the pit goes deeper than the floor: masonry under the floor, so the well is a shaft.
                s.fill(x, bottom, z, x, -rise - 1, z, Voxel.of(Role.STAIR), 0);
                column(s, x, z, core == Core.WELL && d <= PARAPET, d > radius - 2.5);
            }
        }
    }

    /** The top landing, every step and the way out of one column; on the parapet ring a kerb and a wall instead. */
    private void column(FrameSink s, int x, int z, boolean parapet, boolean outer) {
        int w = bucket(x, z);
        int count = count();
        for (int j = Math.floorMod(w - first, perTurn) - perTurn; j < count + landing; j += perTurn) {
            if (j < -landing) {
                continue;
            }
            if (j < 0) {
                s.put(x, 0, z, parapet ? Role.STAIR : Role.FLOOR);
                if (parapet) {
                    s.put(x, 1, z, Role.RAIL, Form.WALL, Direction.UP);
                }
                continue;
            }
            if (j >= count) {
                if (parapet) {
                    s.put(x, 1 - rise, z, Role.RAIL, Form.WALL, Direction.UP);
                }
                continue;
            }
            int h = halves(j);
            int layer = Math.floorDiv(h - 1, 2);
            // A step of the last turn, unless the way out runs under it: masonry down to the bottom floor.
            boolean based = j + perTurn >= count + landing;
            if (parapet) {
                s.put(x, layer, z, Role.STAIR);
                s.put(x, layer + 1, z, Role.RAIL, Form.WALL, Direction.UP);
            } else if (tread == Tread.STAIR) {
                s.put(x, layer, z, Role.STAIR, Form.STAIR, ascent(w));
            } else if ((h & 1) == 1) {
                s.put(x, layer, z, Role.STAIR, Form.SLAB, Direction.UP);
                if (!based) {
                    s.put(x, layer - 1, z, Role.STAIR, Form.SLAB_TOP, Direction.UP);
                }
            } else {
                s.put(x, layer, z, Role.STAIR);
            }
            if (based) {
                s.fill(x, 1 - rise, z, x, layer - 1, z, Voxel.of(Role.STAIR), 0);
            }
            if (outer && !parapet && w % Math.max(1, perTurn / 4) == 0) {
                // Over the head of whoever stands on the step, on the outer wall.
                s.put(x, Math.floorDiv(h, 2) + 3, z, Voxel.of(Role.LIGHT));
            }
        }
    }
}
