package nl.timtoys.corruptedadventure.worldgen.dungeon;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.Arrays;
import java.util.List;

/**
 * Guard boxes behind one enclosing box and a table of the chunk columns they touch: a feature outside the enclosing box
 * costs one comparison, one inside it (the four dungeons lie far apart, so that is most of the world) one table lookup,
 * and only a feature in a guarded column looks at the few boxes there. No allocation; immutable, so worldgen threads
 * share it.
 */
final class GuardIndex {
    final long seed;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;
    /** Per chunk column: minX, minY, minZ, maxX, maxY, maxZ of every box that touches it. */
    private final Long2ObjectOpenHashMap<int[]> columns = new Long2ObjectOpenHashMap<>();

    GuardIndex(long seed, List<BoundingBox> boxes) {
        this.seed = seed;
        int x0 = Integer.MAX_VALUE;
        int y0 = Integer.MAX_VALUE;
        int z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE;
        int y1 = Integer.MIN_VALUE;
        int z1 = Integer.MIN_VALUE;
        for (BoundingBox box : boxes) {
            x0 = Math.min(x0, box.minX());
            y0 = Math.min(y0, box.minY());
            z0 = Math.min(z0, box.minZ());
            x1 = Math.max(x1, box.maxX());
            y1 = Math.max(y1, box.maxY());
            z1 = Math.max(z1, box.maxZ());
            int[] corners = {box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()};
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                    columns.merge(ChunkPos.asLong(cx, cz), corners, GuardIndex::concat);
                }
            }
        }
        minX = x0;
        minY = y0;
        minZ = z0;
        maxX = x1;
        maxY = y1;
        maxZ = z1;
        columns.trim();
    }

    boolean contains(int x, int y, int z) {
        if (x < minX || x > maxX || z < minZ || z > maxZ || y < minY || y > maxY) {
            return false;
        }
        int[] boxes = columns.get(ChunkPos.asLong(x >> 4, z >> 4));
        if (boxes == null) {
            return false;
        }
        for (int i = 0; i < boxes.length; i += 6) {
            if (x >= boxes[i] && y >= boxes[i + 1] && z >= boxes[i + 2]
                    && x <= boxes[i + 3] && y <= boxes[i + 4] && z <= boxes[i + 5]) {
                return true;
            }
        }
        return false;
    }

    private static int[] concat(int[] a, int[] b) {
        int[] out = Arrays.copyOf(a, a.length + b.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}
