package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.Map;

/**
 * The chunks GameTest rigs keep loaded, counted per chunk. The rigs of a batch stand next to and above each other in
 * the same chunks, and {@code setChunkForced} does not count: a rig that let its chunks go when it was done unloaded
 * them under its neighbours, whose mobs then stopped ticking and whose mechanisms waited for a chunk that never came
 * back (the flaky crumbling floor of the dungeon runtime, depending on where the runner put the batch). A chunk is let
 * go when the last rig on it is done; the runner lets every forced chunk go when a batch ends. Server thread.
 */
final class ForcedChunks {
    private static final Map<Long, Integer> USERS = new HashMap<>();

    private ForcedChunks() {
    }

    /** Keeps the chunks within {@code radius} chunks of {@code middle} loaded for one more rig. */
    static void hold(ServerLevel level, ChunkPos middle, int radius) {
        for (int x = middle.x - radius; x <= middle.x + radius; x++) {
            for (int z = middle.z - radius; z <= middle.z + radius; z++) {
                USERS.merge(ChunkPos.asLong(x, z), 1, Integer::sum);
                // Always, not only for the first rig: a count left by a rig that never finished (a time-out) must not
                // keep the next run from forcing the chunk the runner let go.
                level.setChunkForced(x, z, true);
            }
        }
    }

    /** One rig less on those chunks; a chunk without rigs is let go. */
    static void release(ServerLevel level, ChunkPos middle, int radius) {
        for (int x = middle.x - radius; x <= middle.x + radius; x++) {
            for (int z = middle.z - radius; z <= middle.z + radius; z++) {
                long chunk = ChunkPos.asLong(x, z);
                Integer users = USERS.get(chunk);
                if (users == null || users <= 1) {
                    USERS.remove(chunk);
                    level.setChunkForced(x, z, false);
                } else {
                    USERS.put(chunk, users - 1);
                }
            }
        }
    }
}
