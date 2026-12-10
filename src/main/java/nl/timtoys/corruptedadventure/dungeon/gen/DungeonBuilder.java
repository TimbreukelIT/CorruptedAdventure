package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Plan to blocks, chunk by chunk: the elements that reach the chunk, one role buffer, the passes in their fixed order
 * (carve, structure, shell, light, connect; then blend and write), and the canvas. Used by worldgen (one chunk) and by
 * commands and tests (the whole dungeon). Thread-safe: everything per call.
 */
public final class DungeonBuilder {
    private static final List<Pass> ROLES = List.of(new CarvePass(), new StructurePass(), new ShellPass(),
            new LightPass(), new ConnectPass());
    private static final Pass BLEND = new BlendPass();
    private static final Pass WRITE = new WritePass();

    private DungeonBuilder() {
    }

    /** Builds every chunk of the dungeon the canvas may write now. */
    public static void build(DungeonPlan plan, TempleCanvas canvas, DungeonStyle style) {
        BoundingBox clip = canvas.clip();
        if (clip == null) {
            return;
        }
        ChunkIndex index = ChunkIndex.of(plan);
        for (int cx = SectionPos.blockToSectionCoord(clip.minX()); cx <= SectionPos.blockToSectionCoord(clip.maxX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(clip.minZ()); cz <= SectionPos.blockToSectionCoord(clip.maxZ()); cz++) {
                List<Element> elements = index.at(cx, cz);
                RoleBuffer buffer = roles(plan, elements, new ChunkPos(cx, cz));
                if (buffer != null) {
                    // This chunk only, also when the canvas covers the whole dungeon (commands, studio, tests): the
                    // blend walks every column of its canvas and is not idempotent.
                    TempleCanvas chunk = canvas.within(new BoundingBox(SectionPos.sectionToBlockCoord(cx), clip.minY(),
                            SectionPos.sectionToBlockCoord(cz), SectionPos.sectionToBlockCoord(cx, 15), clip.maxY(),
                            SectionPos.sectionToBlockCoord(cz, 15)));
                    PassContext ctx = new PassContext(plan, elements, chunk, style);
                    BLEND.run(buffer, ctx);
                    WRITE.run(buffer, ctx);
                }
            }
        }
    }

    /**
     * The roles of one world chunk after all role passes, without writing anything (plan maps, tests); null when no
     * element reaches the chunk.
     */
    @Nullable
    public static RoleBuffer roles(DungeonPlan plan, ChunkPos chunk) {
        return roles(plan, ChunkIndex.of(plan).at(chunk), chunk);
    }

    @Nullable
    private static RoleBuffer roles(DungeonPlan plan, List<Element> elements, ChunkPos chunk) {
        if (elements.isEmpty()) {
            return null;
        }
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Element element : elements) {
            BoundingBox extent = element.extent();
            minY = Math.min(minY, extent.minY() - RoleBuffer.MARGIN);
            maxY = Math.max(maxY, extent.maxY() + RoleBuffer.MARGIN);
        }
        minY = Math.max(minY, plan.bounds().minY());
        maxY = Math.min(maxY, plan.bounds().maxY());
        if (minY > maxY) {
            return null;
        }
        BoundingBox columns = plan.site().local(new BoundingBox(chunk.getMinBlockX(), 0, chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), 0, chunk.getMaxBlockZ()));
        RoleBuffer buffer = new RoleBuffer(new BoundingBox(columns.minX(), minY, columns.minZ(), columns.maxX(), maxY,
                columns.maxZ()));
        PassContext ctx = new PassContext(plan, elements, null, null);
        for (Pass pass : ROLES) {
            pass.run(buffer, ctx);
        }
        return buffer;
    }
}
