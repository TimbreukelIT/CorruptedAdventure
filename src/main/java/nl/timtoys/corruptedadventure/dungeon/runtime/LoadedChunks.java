package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Whether chunks are in memory right now. {@code Level.isLoaded} and {@code hasChunksAt} also say yes for a chunk that
 * only has a ticket so far (a player flew or teleported within view distance of it): reading a block there makes the
 * server thread wait until the chunk is generated or read from disk, seconds in new terrain. What the dungeon runtime
 * does on its own (not because a player stands there) asks this instead and comes back when the chunk is there.
 * Server thread.
 */
public final class LoadedChunks {
    private LoadedChunks() {
    }

    public static boolean has(ServerLevel level, BlockPos pos) {
        return level.getChunkSource().getChunkNow(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ())) != null;
    }

    /** Every chunk the box touches, the box grown sideways by {@code margin} blocks. */
    public static boolean has(ServerLevel level, BoundingBox box, int margin) {
        ServerChunkCache chunks = level.getChunkSource();
        int maxX = SectionPos.blockToSectionCoord(box.maxX() + margin);
        int maxZ = SectionPos.blockToSectionCoord(box.maxZ() + margin);
        for (int x = SectionPos.blockToSectionCoord(box.minX() - margin); x <= maxX; x++) {
            for (int z = SectionPos.blockToSectionCoord(box.minZ() - margin); z <= maxZ; z++) {
                if (chunks.getChunkNow(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }
}
