package nl.timtoys.corruptedadventure.gametest;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInfo;
import net.minecraft.gametest.framework.GameTestListener;
import net.minecraft.gametest.framework.GameTestRunner;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;

import java.util.concurrent.locks.LockSupport;

/**
 * What a test builds outside its own structure. The framework looks after the structure only: it waits until the
 * structure's chunks tick and it clears the structure's space, and nothing else.
 */
final class GameTestStage {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long WAIT_NANOS = 20_000_000_000L;

    private GameTestStage() {
    }

    /**
     * Forces the chunks within {@code radius} chunks of {@code middle} and returns once each of them ticks its
     * entities. A forced chunk gets there some time later, and the test server never waits between its ticks: until
     * then an entity added to it is not found by its id or by a search, and does not move.
     *
     * <p>There is no way back on purpose. The framework lets every forced chunk go when the batch ends, and a chunk has
     * one forced ticket only: letting go earlier would also take the chunks the framework forced for the tests beside
     * this one, and their mobs would stand still.
     */
    static void force(ServerLevel level, BlockPos middle, int radius) {
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                level.setChunkForced((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z, true);
            }
        }
        long deadline = System.nanoTime() + WAIT_NANOS;
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = middle.offset(16 * x, 0, 16 * z);
                while (!level.isPositionEntityTicking(pos)) {
                    if (System.nanoTime() > deadline) {
                        throw new IllegalStateException("Chunk " + new ChunkPos(pos) + " does not tick its entities");
                    }
                    // The chunk's own work is waiting for the server thread, which is here.
                    if (!level.getChunkSource().pollTask()) {
                        LockSupport.parkNanos(100_000L);
                    }
                }
            }
        }
    }

    /**
     * Runs {@code teardown} when the test fails. A test that passes takes its stage down itself; one that fails stops
     * where it stands, and what it leaves is a roof over the tests beside it and under it for the rest of the run.
     */
    static void onFailure(GameTestHelper helper, Runnable teardown) {
        helper.testInfo.addListener(new GameTestListener() {
            @Override
            public void testStructureLoaded(GameTestInfo test) {
            }

            @Override
            public void testPassed(GameTestInfo test, GameTestRunner runner) {
            }

            @Override
            public void testFailed(GameTestInfo test, GameTestRunner runner) {
                try {
                    teardown.run();
                } catch (RuntimeException e) {
                    // The failure that brought us here is the one to report.
                    LOGGER.error("Teardown of failed test {} failed", test.getTestName(), e);
                }
            }

            @Override
            public void testAddedForRerun(GameTestInfo oldTest, GameTestInfo newTest, GameTestRunner runner) {
            }
        });
    }
}
