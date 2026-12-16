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

/**
 * The climb to the tower window (torenvenster): a narrow winding stair of single steps round a one-block newel, from the
 * gatehouse floor up through the tower's masonry to a landing at its face, where a barred slit looks out over the slid
 * bank to the land of ring 2: the one glimpse of what lies beyond, before the fight. Plan coordinates.
 *
 * @param newel  the newel's column at the gatehouse floor (the first step's block lies at its y)
 * @param steps  cells up; the last one is the landing, level with the step before it (a flight's top step lies in
 *               the layer of the floor it reaches)
 * @param first  the cell of the first step: 0 east, then clockwise seen from above; beside the newel (even) it is
 *               stepped onto from outside the shaft
 * @param window the window's lower block in the tower's face, beside the landing
 */
public record TowerClimb(BlockPos newel, int steps, int first, BlockPos window) implements Module {
    /** The eight cells round the newel, clockwise from east seen from above. */
    private static final int[][] CELLS = {{1, 0}, {1, 1}, {0, 1}, {-1, 1}, {-1, 0}, {-1, -1}, {0, -1}, {1, -1}};
    /** Free above the landing's feet. */
    static final int HEAD = 3;

    private int[] cell(int i) {
        return CELLS[Math.floorMod(first + i, CELLS.length)];
    }

    /** Where the feet stand on the landing. */
    public BlockPos landing() {
        int[] c = cell(steps - 1);
        return newel.offset(c[0], steps - 1, c[1]);
    }

    private int top() {
        return newel.getY() + steps + HEAD - 1;
    }

    @Override
    public BoundingBox bounds() {
        BoundingBox shaft = new BoundingBox(newel.getX() - 1, newel.getY(), newel.getZ() - 1, newel.getX() + 1, top(),
                newel.getZ() + 1);
        return BoundingBox.encapsulatingBoxes(java.util.List.of(shaft, new BoundingBox(window.getX(), window.getY(),
                window.getZ(), window.getX(), window.getY() + 1, window.getZ()))).orElseThrow();
    }

    public Shape shape() {
        return new Shape.Box(new BoundingBox(newel.getX() - 1, newel.getY(), newel.getZ() - 1, newel.getX() + 1, top(),
                newel.getZ() + 1));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        int y0 = newel.getY();
        s.fill(newel.getX(), y0, newel.getZ(), newel.getX(), top(), newel.getZ(), Voxel.of(Role.PILLAR), 1);
        for (int i = 0; i < steps; i++) {
            int[] c = cell(i);
            int x = newel.getX() + c[0];
            int z = newel.getZ() + c[1];
            boolean landing = i == steps - 1;
            int y = y0 + (landing ? i - 1 : i);
            if (i < CELLS.length) {
                // The first turn stands on the floor: no hollow under it.
                s.fill(x, y0, z, x, y - 1, z, Voxel.of(Role.WALL), 1);
            }
            s.put(x, y, z, landing ? Voxel.of(Role.FLOOR) : Voxel.of(Role.STAIR, Form.STAIR, ascent(i)), 1);
            s.fill(x, y + 1, z, x, Math.min(top(), y + CELLS.length - 1), z, Voxel.AIR, 1);
        }
        // A parapet where the landing looks down the well onto the steps a turn below.
        int[] next = cell(steps);
        BlockPos landing = landing();
        s.put(newel.getX() + next[0], landing.getY(), newel.getZ() + next[1], Voxel.of(Role.RAIL, Form.WALL, Direction.UP), 2);
        s.fill(window.getX(), window.getY(), window.getZ(), window.getX(), window.getY() + 1, window.getZ(),
                Voxel.of(Role.RAIL, Form.PANE, Direction.UP), 2);
    }

    /**
     * Up the stair: the way one comes in from the cell before. Whoever rounds a corner arrives on its low half and turns
     * on its high one, so no step is ever met from the side of its high half. The first step, in a cell beside the
     * newel, is met from outside the shaft: it faces the newel (the cell before it is masonry, a turn higher).
     */
    private Direction ascent(int i) {
        int[] b = cell(i);
        if (i == 0 && (b[0] == 0 || b[1] == 0)) {
            return Direction.fromDelta(-b[0], 0, -b[1]);
        }
        int[] a = cell(i - 1);
        int dx = b[0] - a[0];
        int dz = b[1] - a[1];
        if (dx != 0) {
            return dx > 0 ? Direction.EAST : Direction.WEST;
        }
        return dz > 0 ? Direction.SOUTH : Direction.NORTH;
    }
}
