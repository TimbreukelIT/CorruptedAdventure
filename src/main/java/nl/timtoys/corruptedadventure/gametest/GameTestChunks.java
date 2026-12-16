package nl.timtoys.corruptedadventure.gametest;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.locks.LockSupport;

/**
 * Keeps the chunks a GameTest builds and fights in loaded and ticking. A mock player holds no chunks and the runner
 * keeps only the chunks of a test's own structure, while the halls, arenas and temples of these tests reach far past
 * that one block.
 *
 * <p>A test never lets a held chunk go. Forced chunks are one plain set for the whole level, and the tests of a batch
 * stand in the same chunks: one that ends first and lets its chunks go takes them away under the tests that still run,
 * whose mobs then stop ticking and whose blocks are no longer there for the game. The runner lets every forced chunk go
 * when the batch is over.
 */
final class GameTestChunks {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** At most this long for the chunks to start ticking; a test goes on without them after that, with a warning. */
    private static final long SETTLE_NANOS = 5_000_000_000L;

    private GameTestChunks() {
    }

    /** Holds the square of chunks {@code radius} round the chunk of {@code centre}. */
    static void hold(ServerLevel level, BlockPos centre, int radius) {
        ChunkPos middle = new ChunkPos(centre);
        hold(level, middle.x - radius, middle.z - radius, middle.x + radius, middle.z + radius);
    }

    /** Holds every chunk {@code box} touches. */
    static void hold(ServerLevel level, BoundingBox box) {
        hold(level, SectionPos.blockToSectionCoord(box.minX()), SectionPos.blockToSectionCoord(box.minZ()),
                SectionPos.blockToSectionCoord(box.maxX()), SectionPos.blockToSectionCoord(box.maxZ()));
    }

    private static void hold(ServerLevel level, int minX, int minZ, int maxX, int maxZ) {
        List<BlockPos> chunks = new ArrayList<>();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                level.setChunkForced(x, z, true);
                chunks.add(new ChunkPos(x, z).getWorldPosition());
            }
        }
        settle(level, chunks);
    }

    /**
     * Runs the chunk tasks until entities tick in every one of the chunks: the test server ticks flat out and does not
     * wait for that, and a mob spawned in a chunk that is not there yet for the entities cannot even be found.
     */
    private static void settle(ServerLevel level, List<BlockPos> chunks) {
        long deadline = System.nanoTime() + SETTLE_NANOS;
        while (!chunks.stream().allMatch(level::isPositionEntityTicking)) {
            if (System.nanoTime() >= deadline) {
                LOGGER.warn("GameTest chunks round {} do not tick yet; mobs there may not be found or stand still",
                        chunks.get(chunks.size() / 2));
                return;
            }
            if (!level.getChunkSource().pollTask()) {
                LockSupport.parkNanos(100_000L);
            }
        }
    }
}
