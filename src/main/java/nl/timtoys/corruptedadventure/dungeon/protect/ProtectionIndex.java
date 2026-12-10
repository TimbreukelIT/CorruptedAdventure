package nl.timtoys.corruptedadventure.dungeon.protect;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * World boxes by chunk, for a block lookup on a hot path (fluids, explosions): a position outside the box round
 * everything is turned down with a few comparisons, inside it costs one map lookup and the boxes of that chunk. No
 * allocation per lookup. Immutable.
 */
final class ProtectionIndex {
    static final ProtectionIndex EMPTY = new ProtectionIndex(Map.of());

    private record Entry(BoundingBox box, String owner) {
    }

    private final Long2ObjectOpenHashMap<Entry[]> byChunk = new Long2ObjectOpenHashMap<>();
    private final boolean empty;
    private final int minX;
    private final int minY;
    private final int minZ;
    private final int maxX;
    private final int maxY;
    private final int maxZ;

    /** @param boxesByOwner world boxes per owner (a dungeon's id) */
    ProtectionIndex(Map<String, List<BoundingBox>> boxesByOwner) {
        Long2ObjectOpenHashMap<List<Entry>> lists = new Long2ObjectOpenHashMap<>();
        int x0 = Integer.MAX_VALUE, y0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE;
        int x1 = Integer.MIN_VALUE, y1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE;
        for (Map.Entry<String, List<BoundingBox>> owner : boxesByOwner.entrySet()) {
            for (BoundingBox box : owner.getValue()) {
                Entry entry = new Entry(box, owner.getKey());
                for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                    for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                        lists.computeIfAbsent(ChunkPos.asLong(cx, cz), key -> new ArrayList<>()).add(entry);
                    }
                }
                x0 = Math.min(x0, box.minX());
                y0 = Math.min(y0, box.minY());
                z0 = Math.min(z0, box.minZ());
                x1 = Math.max(x1, box.maxX());
                y1 = Math.max(y1, box.maxY());
                z1 = Math.max(z1, box.maxZ());
            }
        }
        lists.long2ObjectEntrySet().forEach(e -> byChunk.put(e.getLongKey(), e.getValue().toArray(Entry[]::new)));
        empty = byChunk.isEmpty();
        minX = x0;
        minY = y0;
        minZ = z0;
        maxX = x1;
        maxY = y1;
        maxZ = z1;
    }

    boolean contains(int x, int y, int z) {
        return owner(x, y, z) != null;
    }

    /** The owner of a box holding the position (the first one indexed), or null. */
    @Nullable
    String owner(int x, int y, int z) {
        if (empty || x < minX || x > maxX || y < minY || y > maxY || z < minZ || z > maxZ) {
            return null;
        }
        Entry[] entries = byChunk.get(ChunkPos.asLong(x >> 4, z >> 4));
        if (entries != null) {
            for (Entry entry : entries) {
                BoundingBox box = entry.box();
                if (x >= box.minX() && x <= box.maxX() && y >= box.minY() && y <= box.maxY() && z >= box.minZ()
                        && z <= box.maxZ()) {
                    return entry.owner();
                }
            }
        }
        return null;
    }
}
