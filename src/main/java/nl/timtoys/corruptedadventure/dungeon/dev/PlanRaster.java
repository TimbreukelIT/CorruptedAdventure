package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.Arrays;

/**
 * The roles of a plan in a box, for the maps and the studio, without writing a block: every element's shape carved
 * to air, then every module emitting (the order of D1's carve and structure passes), the higher priority winning.
 * <p>
 * Until the engine core (D1) is merged this does not run its shell, light and connect passes: rock round a room
 * reads {@link Voxel#KEEP}. INT-E switches it to {@code ChunkIndex} and the real passes (D2.md §7).
 */
public final class PlanRaster {
    /** Largest box rastered at once (voxels): a map slice, or one chunk column of the studio. */
    static final long MAX_VOLUME = 4_000_000L;

    private PlanRaster() {
    }

    /** One layer of the plan, over its whole bounds. */
    public static RoleBuffer.View slice(DungeonPlan plan, int localY) {
        BoundingBox bounds = plan.bounds();
        return fill(plan, new BoundingBox(bounds.minX(), localY, bounds.minZ(), bounds.maxX(), localY, bounds.maxZ()));
    }

    /** The roles in {@code area} (plan-local); {@link Voxel#KEEP} outside it. */
    public static Raster fill(DungeonPlan plan, BoundingBox area) {
        Raster raster = new Raster(area);
        for (Element element : plan.elements()) {
            BoundingBox shape = element.shape().bounds();
            if (!shape.intersects(area)) {
                continue;
            }
            for (int y = Math.max(shape.minY(), area.minY()); y <= Math.min(shape.maxY(), area.maxY()); y++) {
                for (int z = Math.max(shape.minZ(), area.minZ()); z <= Math.min(shape.maxZ(), area.maxZ()); z++) {
                    for (int x = Math.max(shape.minX(), area.minX()); x <= Math.min(shape.maxX(), area.maxX()); x++) {
                        if (element.shape().contains(x, y, z)) {
                            raster.put(x, y, z, Voxel.AIR, element.priority());
                        }
                    }
                }
            }
        }
        for (Element element : plan.elements()) {
            if (element.module().bounds().intersects(area)) {
                element.module().emit(raster, new ModuleContext(plan, area, element.priority()));
            }
        }
        return raster;
    }

    /** A box of roles with the priority each was put with. */
    public static final class Raster implements RoleBuffer.Sink {
        private final BoundingBox area;
        private final Voxel[] voxels;
        private final int[] priorities;

        Raster(BoundingBox area) {
            long volume = (long) area.getXSpan() * area.getYSpan() * area.getZSpan();
            if (volume > MAX_VOLUME) {
                throw new IllegalArgumentException("Too big to raster at once: " + area + " (" + volume + " voxels)");
            }
            this.area = area;
            this.voxels = new Voxel[(int) volume];
            this.priorities = new int[voxels.length];
            Arrays.fill(voxels, Voxel.KEEP);
            Arrays.fill(priorities, Integer.MIN_VALUE);
        }

        public BoundingBox area() {
            return area;
        }

        @Override
        public Voxel get(int x, int y, int z) {
            return area.isInside(x, y, z) ? voxels[index(x, y, z)] : Voxel.KEEP;
        }

        @Override
        public void put(int x, int y, int z, Voxel v, int priority) {
            if (!area.isInside(x, y, z)) {
                return;
            }
            int i = index(x, y, z);
            if (priority >= priorities[i]) {
                voxels[i] = v;
                priorities[i] = priority;
            }
        }

        private int index(int x, int y, int z) {
            return ((y - area.minY()) * area.getZSpan() + (z - area.minZ())) * area.getXSpan() + (x - area.minX());
        }
    }
}
