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

import java.util.List;

/**
 * A low crypt: aisles along x between rows of square pillars, each aisle under a shallow barrel vault, a rib over every
 * line of pillars and a pointed arcade between the pillars of a row; walls of {@value #WALL} with responds where the
 * ribs land, a cornice at the springing, lamp niches in the walls. In the plan's own coordinates.
 *
 * @param inside    the free room: x and z the interior, minY the walking level (the floor block one lower), maxY the
 *                  highest block of the vault (the ceiling's top layer)
 * @param rows      the z ranges ({min, max}) of the pillar rows
 * @param columns   the x ranges of the pillars in every row
 * @param extra     more pillars (inside), floor to vault
 * @param springing the highest free layer against the walls and in the arcades' feet
 * @param rise      how far the aisles' crowns rise above the springing
 * @param niches    lamp niches: the free foot of each, in the inner wall layer or in a pillar
 */
public record PillaredVault(BoundingBox inside, List<int[]> rows, List<int[]> columns, List<BoundingBox> extra,
                            int springing, int rise, List<BlockPos> niches) implements Module {
    static final int WALL = 2;

    public PillaredVault {
        rows = List.copyOf(rows);
        columns = List.copyOf(columns);
        extra = List.copyOf(extra);
        niches = List.copyOf(niches);
    }

    public int floor() {
        return inside.minY() - 1;
    }

    public int top() {
        return inside.maxY();
    }

    @Override
    public BoundingBox bounds() {
        return new BoundingBox(inside.minX() - WALL, floor(), inside.minZ() - WALL, inside.maxX() + WALL, top(),
                inside.maxZ() + WALL);
    }

    public Shape shape() {
        return new Shape.Box(bounds());
    }

    /** Whether a pillar of the rows or an extra one stands on this column. */
    public boolean pillar(int x, int z) {
        if (range(rows, z) != null && range(columns, x) != null) {
            return true;
        }
        for (BoundingBox box : extra) {
            if (x >= box.minX() && x <= box.maxX() && z >= box.minZ() && z <= box.maxZ()) {
                return true;
            }
        }
        return false;
    }

    /** The highest free layer of an interior column that is no pillar. */
    public int intrados(int x, int z) {
        if (range(rows, z) != null) {
            // The arcade: pointed between two pillars, lowest beside them.
            return springing - 1 + (distanceToColumn(x) >= 2 ? 1 : 0);
        }
        int[] band = band(z);
        double centre = (band[0] + band[1]) / 2.0;
        double radius = (band[1] - band[0] + 1) / 2.0 + 0.5;
        double d = Math.abs(z - centre) / radius;
        return springing + (int) Math.floor(rise * Math.sqrt(Math.max(0.0, 1.0 - d * d)));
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
                if (x < inside.minX() || x > inside.maxX() || z < inside.minZ() || z > inside.maxZ()) {
                    wall(s, x, z);
                } else if (pillar(x, z)) {
                    s.put(x, floor(), z, Role.FLOOR_ACCENT);
                    s.fill(x, inside.minY(), z, x, top(), z, Voxel.of(Role.PILLAR), 0);
                } else {
                    interior(s, x, z);
                }
            }
        }
        for (BlockPos niche : niches) {
            s.fill(niche.getX(), niche.getY(), niche.getZ(), niche.getX(), niche.getY() + 1, niche.getZ(), Voxel.AIR, 2);
            s.put(niche.getX(), niche.getY() + 2, niche.getZ(), Voxel.of(Role.ARCH), 2);
        }
    }

    private void wall(FrameSink s, int x, int z) {
        s.fill(x, floor(), z, x, top(), z, Voxel.of(Role.WALL), 0);
        // Responds on the inner layer where a rib or an arcade lands.
        boolean innerX = (x == inside.minX() - 1 || x == inside.maxX() + 1) && z >= inside.minZ() && z <= inside.maxZ();
        boolean innerZ = (z == inside.minZ() - 1 || z == inside.maxZ() + 1) && x >= inside.minX() && x <= inside.maxX();
        if (innerX && range(rows, z) != null || innerZ && range(columns, x) != null) {
            s.fill(x, inside.minY(), z, x, springing, z, Voxel.of(Role.PILLAR), 0);
        }
    }

    private void interior(FrameSink s, int x, int z) {
        boolean border = x == inside.minX() || x == inside.maxX() || z == inside.minZ() || z == inside.maxZ();
        boolean rib = range(columns, x) != null || range(rows, z) != null;
        s.put(x, floor(), z, border || rib ? Role.FLOOR_ACCENT : Role.FLOOR);
        int high = intrados(x, z);
        for (int y = high + 1; y <= top(); y++) {
            s.put(x, y, z, rib && y == high + 1 ? Role.ARCH : Role.CEILING);
        }
        Direction toWall = toWall(x, z);
        if (toWall != null && springing <= high) {
            s.put(x, springing, z, Role.WALL_TRIM, Form.STAIR_TOP, toWall);
        }
    }

    /** The side of the nearest wall for a column along it, or null. */
    private Direction toWall(int x, int z) {
        if (x == inside.minX()) {
            return Direction.WEST;
        }
        if (x == inside.maxX()) {
            return Direction.EAST;
        }
        if (z == inside.minZ()) {
            return Direction.NORTH;
        }
        return z == inside.maxZ() ? Direction.SOUTH : null;
    }

    /** The aisle between two rows (or a row and a wall) holding {@code z}. */
    private int[] band(int z) {
        int low = inside.minZ();
        int high = inside.maxZ();
        for (int[] row : rows) {
            if (row[1] < z) {
                low = Math.max(low, row[1] + 1);
            } else if (row[0] > z) {
                high = Math.min(high, row[0] - 1);
            }
        }
        return new int[]{low, high};
    }

    private int distanceToColumn(int x) {
        int best = Integer.MAX_VALUE;
        for (int[] column : columns) {
            best = Math.min(best, x < column[0] ? column[0] - x : x > column[1] ? x - column[1] : 0);
        }
        return best;
    }

    private static int[] range(List<int[]> ranges, int v) {
        for (int[] range : ranges) {
            if (v >= range[0] && v <= range[1]) {
                return range;
            }
        }
        return null;
    }
}
