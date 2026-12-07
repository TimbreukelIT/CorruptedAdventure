package nl.timtoys.corruptedadventure.temple.sun;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape.Cell;
import org.junit.jupiter.api.Test;

class SunTempleShapeTest {
    private static boolean open(int x, int y, int z) {
        return SunTempleShape.at(x, y, z) == Cell.AIR;
    }

    private static boolean standable(int x, int y, int z) {
        Cell below = SunTempleShape.at(x, y - 1, z);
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
    void theWayInLeadsFromTheTopToTheArenaAndOutThroughTheCanyon() {
        Set<String> reached = walk(-43, SunTempleShape.PLATEAU, -8);
        assertTrue(reached.contains("-25," + SunTempleShape.TERRACE + ",-40"), "the terrace gallery");
        assertTrue(reached.contains("0,0,-45"), "the temple hall");
        assertTrue(reached.contains("0,0,-8"), "the arena");
        assertTrue(reached.contains("0,0," + (SunTempleShape.GATE_Z + 2)), "gate Z");
        assertTrue(reached.stream().anyMatch(spot -> spot.endsWith(",0,50")), "the winding canyon");
    }

    @Test
    void theArenaOnlyOpensThroughItsTwoGates() {
        for (int x = -40; x <= 40; x++) {
            for (int z = -26; z <= 40; z++) {
                double r = SunTempleShape.radius(x, z);
                if (r > SunTempleShape.ARENA_RADIUS + 2.0 && r <= SunTempleShape.ARENA_RADIUS + 3.0
                        && Math.abs(x) > SunTempleShape.GATE_HALF
                        && !(z < 0 && Math.abs(x) <= 20)) {
                    // Beside the facade's open forecourt, behind the niches, the wall is higher than anyone jumps from the top tribune step.
                    for (int y = 5; y <= 9; y++) {
                        assertTrue(!open(x, y, z), "hole in the arena wall at " + x + "," + y + "," + z);
                    }
                }
            }
        }
    }

    @Test
    void theFloorIsFortySevenAcrossWithEightPillarsAndFreeSockets() {
        assertTrue(SunTempleShape.isFloor(23, 0) && !SunTempleShape.isFloor(24, 0));
        assertEquals(8, SunTempleShape.pillars().length);
        for (int[] pillar : SunTempleShape.pillars()) {
            assertTrue(SunTempleShape.isFloor(pillar[0], pillar[1]));
            assertTrue(!open(pillar[0], 1, pillar[1]), "pillar missing");
        }
        for (int[] socket : SunTempleShape.sockets()) {
            assertTrue(open(socket[0], 0, socket[1]) && !open(socket[0], -1, socket[1]));
        }
    }

    @Test
    void theTempleStaysWithinItsOwnGround() {
        int outer = SunTempleShape.EXTENT + 1;
        for (int i = -outer; i <= outer; i++) {
            assertTrue(!SunTempleShape.inFootprint(outer, i) && !SunTempleShape.inFootprint(-outer, i));
            assertTrue(!SunTempleShape.inFootprint(i, outer) && !SunTempleShape.inFootprint(i, -outer));
        }
    }
}
