package nl.timtoys.corruptedadventure.temple.unbound;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChainedPitLayoutTest {
    @Test
    void everyPlatformIsItsOwnPart() {
        assertEquals(ChainedPitLayout.Part.CENTRE, ChainedPitLayout.columnAt(0, 0).part());
        for (int i = 0; i < 4; i++) {
            int[] socket = ChainedPitLayout.SOCKETS[i];
            int[] between = ChainedPitLayout.BETWEEN[i];
            assertEquals(ChainedPitLayout.Part.socket(i), ChainedPitLayout.columnAt(socket[0], socket[1]).part());
            assertEquals(ChainedPitLayout.Part.between(i), ChainedPitLayout.columnAt(between[0], between[1]).part());
        }
    }

    @Test
    void theWholeArenaCanBeWalkedFromTheGate() {
        Set<Long> reached = walk(column -> true);
        for (int[] socket : ChainedPitLayout.SOCKETS) {
            assertTrue(reached.contains(key(socket[0] + 1, socket[1])));
        }
        for (int[] between : ChainedPitLayout.BETWEEN) {
            assertTrue(reached.contains(key(between[0], between[1])));
        }
        assertTrue(reached.contains(key(0, 0)));
    }

    @Test
    void withoutTheSmallPlatformsTheSocketsStillReachTheCentre() {
        Set<Long> reached = walk(column -> column.part().ordinal() < ChainedPitLayout.Part.BETWEEN_NORTH_EAST.ordinal()
                || column.part() == ChainedPitLayout.Part.DRAWBRIDGE);
        for (int[] socket : ChainedPitLayout.SOCKETS) {
            assertTrue(reached.contains(key(socket[0] + 1, socket[1])));
        }
        assertFalse(reached.contains(key(ChainedPitLayout.BETWEEN_OFFSET, ChainedPitLayout.BETWEEN_OFFSET)));
    }

    @Test
    void theArenaEndsAtThePitAndTheMist() {
        assertTrue(ChainedPitLayout.insideArena(0, -10, 0, 18, 24));
        assertFalse(ChainedPitLayout.insideArena(0, -19, 0, 18, 24));
        assertFalse(ChainedPitLayout.insideArena(0, ChainedPitLayout.RIM_Y, ChainedPitLayout.EXIT_Z, 18, 24));
    }

    /** Flood fill over walkable columns (floor, not rail) starting at the foot of the gate. */
    private static Set<Long> walk(Predicate<ChainedPitLayout.Column> stands) {
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> open = new ArrayDeque<>();
        open.add(new int[]{0, ChainedPitLayout.GATE_Z - 1});
        while (!open.isEmpty()) {
            int[] at = open.poll();
            ChainedPitLayout.Column column = ChainedPitLayout.columnAt(at[0], at[1]);
            if (column.part() == ChainedPitLayout.Part.NONE || column.rail() || !stands.test(column) || !seen.add(key(at[0], at[1]))) {
                continue;
            }
            open.add(new int[]{at[0] + 1, at[1]});
            open.add(new int[]{at[0] - 1, at[1]});
            open.add(new int[]{at[0], at[1] + 1});
            open.add(new int[]{at[0], at[1] - 1});
        }
        return seen;
    }

    private static long key(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }
}
