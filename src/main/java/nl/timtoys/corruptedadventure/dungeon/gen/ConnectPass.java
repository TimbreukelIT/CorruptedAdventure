package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * Works out how walls, panes and fences join their neighbours and how stairs turn their corners, from the roles alone
 * for the chunk itself, looking into the margin, so a wall crossing a chunk edge is joined on both sides. The bits go to the writer: for walls,
 * panes and fences bit {@code 2D value} per side, {@link #UP} for a wall's post and {@link #TALL} when a full block
 * sits on it; for stairs the corner shape (the order of vanilla's {@code StairsShape}).
 */
final class ConnectPass implements Pass {
    static final int UP = 1 << 4;
    static final int TALL = 1 << 5;
    static final int STRAIGHT = 0;
    static final int INNER_LEFT = 1;
    static final int INNER_RIGHT = 2;
    static final int OUTER_LEFT = 3;
    static final int OUTER_RIGHT = 4;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        BoundingBox core = b.core();
        for (int y = core.minY(); y <= core.maxY(); y++) {
            for (int z = core.minZ(); z <= core.maxZ(); z++) {
                for (int x = core.minX(); x <= core.maxX(); x++) {
                    Voxel v = b.get(x, y, z);
                    if (v.role().open()) {
                        continue;
                    }
                    switch (v.form()) {
                        case WALL, PANE, FENCE -> b.setLinks(x, y, z, sides(b.sink(), x, y, z, v.form()));
                        case STAIR, STAIR_TOP -> b.setLinks(x, y, z, stairShape(b.sink(), x, y, z, v));
                        default -> {
                        }
                    }
                }
            }
        }
    }

    static int sides(RoleBuffer.View b, int x, int y, int z, Form form) {
        int bits = 0;
        for (Direction side : SIDES) {
            if (joins(form, b.get(x + side.getStepX(), y, z + side.getStepZ()))) {
                bits |= 1 << side.get2DDataValue();
            }
        }
        if (form == Form.WALL) {
            int ns = 1 << Direction.NORTH.get2DDataValue() | 1 << Direction.SOUTH.get2DDataValue();
            int ew = 1 << Direction.EAST.get2DDataValue() | 1 << Direction.WEST.get2DDataValue();
            Voxel above = b.get(x, y + 1, z);
            boolean straight = bits == ns || bits == ew;
            if (!straight || above.form() == Form.WALL || above.role() == Role.LIGHT) {
                bits |= UP;
            }
            if (above.isFullSolid()) {
                bits |= TALL;
            }
        }
        return bits;
    }

    private static boolean joins(Form form, Voxel n) {
        if (n.isFullSolid()) {
            return true;
        }
        if (n.role().open()) {
            return false;
        }
        return switch (form) {
            case WALL, PANE -> n.form() == Form.WALL || n.form() == Form.PANE;
            case FENCE -> n.form() == Form.FENCE;
            default -> false;
        };
    }

    /** Vanilla's stair corner rule on voxels. */
    static int stairShape(RoleBuffer.View b, int x, int y, int z, Voxel v) {
        Direction facing = v.facing();
        if (facing.getAxis().isVertical()) {
            return STRAIGHT;
        }
        Voxel front = b.get(x + facing.getStepX(), y, z + facing.getStepZ());
        if (isStair(front) && front.form() == v.form()) {
            Direction other = front.facing();
            if (other.getAxis() != facing.getAxis() && canTakeShape(b, x, y, z, v, other.getOpposite())) {
                return other == facing.getCounterClockWise() ? OUTER_LEFT : OUTER_RIGHT;
            }
        }
        Voxel back = b.get(x - facing.getStepX(), y, z - facing.getStepZ());
        if (isStair(back) && back.form() == v.form()) {
            Direction other = back.facing();
            if (other.getAxis() != facing.getAxis() && canTakeShape(b, x, y, z, v, other)) {
                return other == facing.getCounterClockWise() ? INNER_LEFT : INNER_RIGHT;
            }
        }
        return STRAIGHT;
    }

    private static boolean canTakeShape(RoleBuffer.View b, int x, int y, int z, Voxel v, Direction face) {
        Voxel n = b.get(x + face.getStepX(), y, z + face.getStepZ());
        return !isStair(n) || n.facing() != v.facing() || n.form() != v.form();
    }

    private static boolean isStair(Voxel v) {
        return (v.form() == Form.STAIR || v.form() == Form.STAIR_TOP) && !v.role().open()
                && v.facing().getAxis().isHorizontal();
    }
}
