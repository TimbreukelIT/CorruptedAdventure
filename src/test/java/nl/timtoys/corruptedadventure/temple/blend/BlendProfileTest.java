package nl.timtoys.corruptedadventure.temple.blend;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BlendProfileTest {
    @Test
    void theSlopeRunsFromTheTempleToTheLandWithoutOvershooting() {
        for (int natural : new int[]{-20, -3, 0, 5, 30}) {
            int previous = BlendProfile.height(0.0, 30.0, 0, natural, 1, 0.5);
            assertEquals(0, previous, "against the temple");
            for (int distance = 1; distance <= 30; distance++) {
                int height = BlendProfile.height(distance, 30.0, 0, natural, 3, 0.7);
                assertTrue(height >= Math.min(0, natural) && height <= Math.max(0, natural), "between the two");
                int smooth = BlendProfile.height(distance, 30.0, 0, natural, 1, 0.7);
                assertTrue(Math.abs(smooth - previous) <= 2, "no cliff");
                previous = smooth;
            }
            assertEquals(natural, previous);
        }
    }

    @Test
    void aBigDifferenceGetsAWiderSlopeUpToTheMaximum() {
        assertTrue(BlendProfile.width(16, 40, 20, 0.5) > BlendProfile.width(16, 40, 2, 0.5));
        assertTrue(BlendProfile.width(16, 40, 100, 0.99) <= 40.0);
    }

    @Test
    void aHighEdgeComesDownWithoutAnAlternatingPattern() {
        BlendNoise noise = new BlendNoise(7L);
        int reversals = 0;
        for (int z = 0; z < 64; z++) {
            int last = 16;
            int direction = -1;
            for (int x = 1; x <= 40; x++) {
                double distance = BlendProfile.ragged(x, noise.at(x, z, 11.0, 3), noise.at(x, z, 3.5, 4), -16);
                int height = BlendProfile.height(distance, 36.0, 16, 0, 1, 0.5);
                if (height != last) {
                    int now = Integer.signum(height - last);
                    reversals += now != direction ? 1 : 0;
                    direction = now;
                    last = height;
                }
            }
        }
        assertTrue(reversals < 20, "up and down again " + reversals + " times in 64 lines");
    }

    @Test
    void theNoiseIsPureAndInRange() {
        BlendNoise noise = new BlendNoise(42L);
        for (int x = -40; x < 40; x += 3) {
            double value = noise.at(x, -x, 7.0, 1);
            assertTrue(value >= 0.0 && value < 1.0);
            assertEquals(value, new BlendNoise(42L).at(x, -x, 7.0, 1));
        }
    }
}
