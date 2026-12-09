package nl.timtoys.corruptedadventure.dungeon.gen;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.module.SurfaceModule;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Which elements of a plan reach which world chunk: an element counts for every chunk its extent touches, widened by
 * the role buffer's margin (and for a surface element by the reach of its blend), in plan order. Built once per plan.
 */
public final class ChunkIndex {
    /** How far a surface element's blend may reach beyond its footprint. */
    public static final int BLEND_REACH = 24;
    private static final Map<WardenKind, ChunkIndex> LAST = new EnumMap<>(WardenKind.class);

    private final DungeonPlan plan;
    private final Long2ObjectOpenHashMap<List<Element>> byChunk = new Long2ObjectOpenHashMap<>();

    private ChunkIndex(DungeonPlan plan) {
        this.plan = plan;
        for (Element element : plan.elements()) {
            BoundingBox world = plan.site().world(reach(element));
            for (int cx = SectionPos.blockToSectionCoord(world.minX()); cx <= SectionPos.blockToSectionCoord(world.maxX()); cx++) {
                for (int cz = SectionPos.blockToSectionCoord(world.minZ()); cz <= SectionPos.blockToSectionCoord(world.maxZ()); cz++) {
                    byChunk.computeIfAbsent(ChunkPos.asLong(cx, cz), key -> new ArrayList<>()).add(element);
                }
            }
        }
        byChunk.replaceAll((key, list) -> List.copyOf(list));
        byChunk.trim();
    }

    /** The index of a plan; the last one per kind is remembered (plans are compared by identity). */
    public static ChunkIndex of(DungeonPlan plan) {
        synchronized (LAST) {
            ChunkIndex known = LAST.get(plan.kind());
            if (known != null && known.plan == plan) {
                return known;
            }
        }
        ChunkIndex index = new ChunkIndex(plan);
        synchronized (LAST) {
            LAST.put(plan.kind(), index);
        }
        return index;
    }

    /** The elements that reach the chunk, in plan order; empty for most chunks of the bounds. */
    public List<Element> at(ChunkPos chunk) {
        return at(chunk.x, chunk.z);
    }

    public List<Element> at(int chunkX, int chunkZ) {
        List<Element> elements = byChunk.get(ChunkPos.asLong(chunkX, chunkZ));
        return elements == null ? List.of() : elements;
    }

    /** The local box round an element in which it can change anything. */
    public static BoundingBox reach(Element element) {
        int margin = RoleBuffer.MARGIN + (element.surface() && element.module() instanceof SurfaceModule ? BLEND_REACH : 0);
        return element.extent().inflatedBy(margin);
    }
}
