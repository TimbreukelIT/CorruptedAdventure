package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonBuilder;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * The roles of a plan in a box, for the maps, without writing a block: exactly what the engine's role passes give each
 * world chunk ({@link DungeonBuilder#roles}: carve, structure, shell, light, connect), read back in plan-local
 * coordinates. The chunks of the last plan drawn are kept, so the slices of one map cost a single pass over the dungeon.
 */
public final class PlanRaster {
    /** Largest box rastered at once (voxels): a map slice. */
    static final long MAX_VOLUME = 4_000_000L;
    /** The chunks of the last plan (compared by identity). */
    @Nullable
    private static Chunks last;

    private PlanRaster() {
    }

    /** One layer of the plan, over its whole bounds. */
    public static RoleBuffer.View slice(DungeonPlan plan, int localY) {
        BoundingBox bounds = plan.bounds();
        return fill(plan, new BoundingBox(bounds.minX(), localY, bounds.minZ(), bounds.maxX(), localY, bounds.maxZ()));
    }

    /** The roles in {@code area} (plan-local) as the chunks that write them have them; {@link Voxel#KEEP} elsewhere. */
    public static Raster fill(DungeonPlan plan, BoundingBox area) {
        Raster raster = new Raster(area);
        Chunks chunks = chunks(plan);
        BoundingBox world = plan.site().world(area);
        for (int cx = SectionPos.blockToSectionCoord(world.minX()); cx <= SectionPos.blockToSectionCoord(world.maxX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(world.minZ()); cz <= SectionPos.blockToSectionCoord(world.maxZ()); cz++) {
                RoleBuffer buffer = chunks.at(cx, cz);
                if (buffer != null) {
                    raster.copy(buffer);
                }
            }
        }
        return raster;
    }

    private static synchronized Chunks chunks(DungeonPlan plan) {
        if (last == null || last.plan != plan) {
            last = new Chunks(plan);
        }
        return last;
    }

    /** The role buffers of one plan by world chunk, each worked out when first asked; null where no element reaches. */
    private static final class Chunks {
        private final DungeonPlan plan;
        private final Map<Long, RoleBuffer> byChunk = new HashMap<>();

        Chunks(DungeonPlan plan) {
            this.plan = plan;
        }

        @Nullable
        synchronized RoleBuffer at(int chunkX, int chunkZ) {
            long key = ChunkPos.asLong(chunkX, chunkZ);
            if (!byChunk.containsKey(key)) {
                byChunk.put(key, DungeonBuilder.roles(plan, new ChunkPos(chunkX, chunkZ)));
            }
            return byChunk.get(key);
        }
    }

    /** A box of roles read back from the chunks. */
    public static final class Raster implements RoleBuffer.View {
        private final BoundingBox area;
        private final Voxel[] voxels;

        Raster(BoundingBox area) {
            long volume = (long) area.getXSpan() * area.getYSpan() * area.getZSpan();
            if (volume > MAX_VOLUME) {
                throw new IllegalArgumentException("Too big to raster at once: " + area + " (" + volume + " voxels)");
            }
            this.area = area;
            this.voxels = new Voxel[(int) volume];
            Arrays.fill(voxels, Voxel.KEEP);
        }

        public BoundingBox area() {
            return area;
        }

        @Override
        public Voxel get(int x, int y, int z) {
            return area.isInside(x, y, z) ? voxels[index(x, y, z)] : Voxel.KEEP;
        }

        /** The chunk's own voxels (its core, not the margin it shares with its neighbours) that lie in the area. */
        private void copy(RoleBuffer buffer) {
            BoundingBox core = buffer.core();
            for (int y = Math.max(core.minY(), area.minY()); y <= Math.min(core.maxY(), area.maxY()); y++) {
                for (int z = Math.max(core.minZ(), area.minZ()); z <= Math.min(core.maxZ(), area.maxZ()); z++) {
                    for (int x = Math.max(core.minX(), area.minX()); x <= Math.min(core.maxX(), area.maxX()); x++) {
                        voxels[index(x, y, z)] = buffer.get(x, y, z);
                    }
                }
            }
        }

        private int index(int x, int y, int z) {
            return ((y - area.minY()) * area.getZSpan() + (z - area.minZ())) * area.getXSpan() + (x - area.minX());
        }
    }
}
