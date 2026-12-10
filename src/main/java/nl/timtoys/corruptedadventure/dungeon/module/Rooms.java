package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.function.IntUnaryOperator;

/**
 * The shared body of a hall: walls of {@value #WALL} layers, a floor with a border band, a plinth and a cornice one
 * block out of the wall face, pilasters (and ribs) at most {@value #MAX_BAY} apart so no stretch of wall stays flat,
 * a ceiling over a given profile, and lights hanging from it. Frame: x across (-half to half), y up from the floor
 * block (0), z forward from 0 to length - 1.
 */
final class Rooms {
    static final int WALL = 2;
    static final int MAX_BAY = 8;

    private Rooms() {
    }

    /**
     * @param intrados for each interior x, the highest y of air under the ceiling
     * @param cornice  the y of the cornice along the side walls
     * @param top      the highest y of the room (the ceiling's top layer)
     */
    static void emit(FrameSink s, int half, int length, int top, IntUnaryOperator intrados, int cornice, int bay) {
        BoundingBox box = s.clip(new BoundingBox(-half, 0, 0, half, top, length - 1));
        if (box == null) {
            return;
        }
        int inner = half - WALL;
        int first = WALL;
        int last = length - 1 - WALL;
        int[] ribs = ribs(first, last, bay);
        for (int z = box.minZ(); z <= box.maxZ(); z++) {
            boolean rib = isRib(ribs, z);
            for (int x = box.minX(); x <= box.maxX(); x++) {
                boolean wall = Math.abs(x) > inner || z < first || z > last;
                int ceiling = wall ? top : intrados.applyAsInt(x);
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    if (wall) {
                        s.put(x, y, z, Role.WALL);
                    } else if (y == 0) {
                        boolean border = Math.abs(x) == inner || z == first || z == last;
                        s.put(x, y, z, border ? Role.FLOOR_ACCENT : Role.FLOOR);
                    } else if (y > ceiling) {
                        s.put(x, y, z, rib && y == ceiling + 1 ? Role.ARCH : Role.CEILING);
                    } else {
                        interior(s, x, y, z, inner, first, last, rib, cornice);
                    }
                }
            }
        }
        lights(s, ribs, first, last, intrados);
    }

    private static void interior(FrameSink s, int x, int y, int z, int inner, int first, int last, boolean rib,
                                 int cornice) {
        boolean side = Math.abs(x) == inner;
        boolean end = z == first || z == last;
        if (side && rib) {
            s.put(x, y, z, Role.PILLAR);
        } else if (y == 1 && (side || end)) {
            s.put(x, y, z, Role.WALL_TRIM, Form.SLAB, Direction.UP);
        } else if (y == cornice && side) {
            s.put(x, y, z, Role.WALL_TRIM, Form.STAIR_TOP, x > 0 ? Direction.EAST : Direction.WEST);
        } else if (y == cornice && end) {
            s.put(x, y, z, Role.WALL_TRIM, Form.STAIR_TOP, z == first ? Direction.NORTH : Direction.SOUTH);
        }
    }

    /** Lanterns down the middle: under every rib, or in the middle of the bays when there are none. */
    private static void lights(FrameSink s, int[] ribs, int first, int last, IntUnaryOperator intrados) {
        int y = intrados.applyAsInt(0);
        if (ribs.length == 0) {
            s.put(0, y, (first + last) / 2, Voxel.of(Role.LIGHT));
            return;
        }
        for (int rib : ribs) {
            s.put(0, y, rib, Voxel.of(Role.LIGHT));
        }
    }

    /** The z of the ribs between {@code first} and {@code last}: as few as keep every bay at most {@code bay} long. */
    static int[] ribs(int first, int last, int bay) {
        int span = last - first + 1;
        int bays = Math.max(1, (span + Math.min(bay, MAX_BAY) - 1) / Math.min(bay, MAX_BAY));
        int[] ribs = new int[bays - 1];
        for (int i = 1; i < bays; i++) {
            ribs[i - 1] = first + Math.round(i * span / (float) bays);
        }
        return ribs;
    }

    static boolean isRib(int[] ribs, int z) {
        for (int rib : ribs) {
            if (rib == z) {
                return true;
            }
        }
        return false;
    }
}
