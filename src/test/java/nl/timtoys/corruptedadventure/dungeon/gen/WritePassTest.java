package nl.timtoys.corruptedadventure.dungeon.gen;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.IntSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WritePassTest {
    @Test
    void groundNearTheNaturalSurfaceIsTrustedWithoutAskingTheGenerator() {
        AtomicInteger asked = new AtomicInteger();
        IntSupplier floor = () -> {
            asked.incrementAndGet();
            return -40;
        };
        assertEquals(3, WritePass.shellTop(3, 1, floor), "rough ground, a block or two off the sampled surface");
        assertEquals(-6, WritePass.shellTop(-6, 0, floor), "a dug ditch: lower than the land round it");
        assertEquals(0, asked.get(), "the generator is slow: only asked when the ground is in doubt");
    }

    @Test
    void aTemplesCorniceIsNoGroundForTheShell() {
        // The bell tower's cornice juts out at y 33 over open land at y 0: the heightmap calls that column's ground 34.
        assertEquals(0, WritePass.shellTop(34, 0, () -> 0), "no rock hangs in the air against the tower");
    }

    @Test
    void aSteepCliffBetweenTheSamplesKeepsItsShell() {
        // The interpolated surface sags between the samples below a cliff top: the exact floor says the rock is real.
        assertEquals(20, WritePass.shellTop(20, 9, () -> 20));
        assertEquals(20, WritePass.shellTop(20, 9, () -> 25), "never higher than the ground as it lies now");
    }
}
