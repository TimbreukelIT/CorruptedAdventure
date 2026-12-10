package nl.timtoys.corruptedadventure.dungeon.gen;

import org.junit.jupiter.api.Test;

import java.util.function.IntPredicate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WritePassTest {
    private static final int BOTTOM = -40;
    private static final int UNKNOWN = Integer.MAX_VALUE;

    /** Solid from the bottom up to (not including) {@code top}, and at the given extra heights. */
    private static IntPredicate column(int top, int... extra) {
        return y -> {
            if (y < top) {
                return true;
            }
            for (int e : extra) {
                if (e == y) {
                    return true;
                }
            }
            return false;
        };
    }

    @Test
    void aNaturalColumnKeepsItsGroundAsItLies() {
        assertEquals(3, WritePass.shellTop(3, 3, column(3), BOTTOM));
        assertEquals(-6, WritePass.shellTop(-6, 0, column(-6), BOTTOM), "a dug ditch: lower than the land was");
        // A shallow cave under a thin roof with no opening: the floor is the roof, so the ground counts as it lies.
        IntPredicate cave = y -> y < 12 && (y < 5 || y > 9);
        assertEquals(12, WritePass.shellTop(12, 12, cave, BOTTOM), "its shell stays");
    }

    @Test
    void anUnknownFloorKeepsTheGroundAsItLies() {
        // A ravine broke through the surface under the temple's footing (the worldgen floor would say its bed), or the
        // chunk is finished: the shell seals up to the ground as before, also round the cornice.
        IntPredicate footing = y -> y < -30 || (y >= -21 && y < 0);
        assertEquals(0, WritePass.shellTop(0, UNKNOWN, footing, BOTTOM));
        assertEquals(34, WritePass.shellTop(34, UNKNOWN, column(0, 33), BOTTOM));
    }

    @Test
    void aTemplesCorniceIsNoGroundForTheShell() {
        // The bell tower's cornice juts out at y 33 over the court at y 0: the heightmap calls that column's ground 34.
        assertEquals(0, WritePass.shellTop(34, 0, column(0, 33), BOTTOM), "no rock hangs against the tower");
    }

    @Test
    void theCourtTheTempleDugOutStaysOpenUnderItsEaves() {
        // The land stood at 14 before the temple dug its court down to 0; the cornice still juts out at 33.
        assertEquals(0, WritePass.shellTop(34, 14, column(0, 33), BOTTOM));
    }

    @Test
    void whatATempleBuiltOnTheLandTakesNoShell() {
        assertEquals(0, WritePass.shellTop(44, 0, column(44), BOTTOM), "a solid tower on the land");
        assertEquals(5, WritePass.shellTop(10, 5, column(10), BOTTOM), "a bank the temple heaped up");
    }

    @Test
    void underThinRoofsWalksPastEveryThinRunWithAirUnderIt() {
        assertEquals(0, WritePass.underThinRoofs(40, column(0, 39, 38, 25, 24, 23), BOTTOM), "two roofs over the court");
        assertEquals(30, WritePass.underThinRoofs(30, column(30), BOTTOM), "thick ground is ground");
        assertEquals(12, WritePass.underThinRoofs(12, y -> y == 11, BOTTOM), "a thin roof over nothing stays the ground");
    }
}
