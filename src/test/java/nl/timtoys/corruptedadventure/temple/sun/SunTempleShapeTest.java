package nl.timtoys.corruptedadventure.temple.sun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape.Cell;
import org.junit.jupiter.api.Test;

class SunTempleShapeTest {
    private static final int NATURAL = 22;

    private static boolean open(int x, int y, int z) {
        return SunTempleShape.at(x, y, z, NATURAL) == Cell.AIR;
    }

    private static boolean standable(int x, int y, int z) {
        Cell below = SunTempleShape.at(x, y - 1, z, NATURAL);
        return below != Cell.AIR && below != Cell.KEEP && open(x, y, z) && open(x, y + 1, z);
    }

    /** Every spot a walking player reaches from the start, stepping at most one block up or down. */
    private static Set<String> walk(int x, int y, int z) {
        assertTrue(standable(x, y, z), "start is not standable");
        Set<String> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        queue.add(new int[] {x, y, z});
        seen.add(x + "," + y + "," + z);
        int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        while (!queue.isEmpty()) {
            int[] at = queue.poll();
            for (int[] side : sides) {
                for (int dy = -1; dy <= 1; dy++) {
                    int nx = at[0] + side[0];
                    int ny = at[1] + dy;
                    int nz = at[2] + side[1];
                    if (standable(nx, ny, nz) && seen.add(nx + "," + ny + "," + nz)) {
                        queue.add(new int[] {nx, ny, nz});
                    }
                }
            }
        }
        return seen;
    }

    @Test
    void theWayInLeadsFromThePlateauToTheArenaAndOutThroughTheCanyon() {
        Set<String> reached = walk(-33, SunTempleShape.PLATEAU, -13);
        assertTrue(reached.contains("-24," + SunTempleShape.TERRACE + ",-31"), "the terrace gallery");
        assertTrue(reached.contains("0,0,-30"), "the temple hall");
        assertTrue(reached.contains("0,0,-8"), "the arena");
        assertTrue(reached.contains("0,0,40"), "the canyon behind gate Z");
    }

    @Test
    void theArenaOnlyOpensThroughItsTwoGates() {
        for (int x = -28; x <= 28; x++) {
            for (int z = -28; z <= 28; z++) {
                double r = SunTempleShape.radius(x, z);
                if (r > 19.4 && r <= 20.5 && Math.abs(x) > SunTempleShape.GATE_HALF) {
                    // The wall round the pit is higher than anyone jumps from the top tribune step.
                    for (int y = 2; y <= 5; y++) {
                        assertTrue(!open(x, y, z), "hole in the arena wall at " + x + "," + y + "," + z);
                    }
                }
            }
        }
    }

    @Test
    void theArenaHasEightPillarsAndItsSocketsStandFree() {
        assertEquals(8, SunTempleShape.pillars().length);
        for (int[] pillar : SunTempleShape.pillars()) {
            assertTrue(SunTempleShape.isFloor(pillar[0], pillar[1]));
            assertEquals(11.0, SunTempleShape.radius(pillar[0], pillar[1]), 1.5);
        }
        for (int[] socket : SunTempleShape.sockets()) {
            assertTrue(open(socket[0], 0, socket[1]) && !open(socket[0], -1, socket[1]));
            assertEquals(6.0, SunTempleShape.radius(socket[0], socket[1]), 0.5);
        }
    }
}
