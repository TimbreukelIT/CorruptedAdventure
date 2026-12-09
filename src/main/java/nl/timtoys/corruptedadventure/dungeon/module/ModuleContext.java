package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;

/**
 * What a module may know while it emits: the plan, the part being drawn now, the priority of its element, and
 * randomness that depends only on the local position (the same dungeon looks the same in every world).
 */
public final class ModuleContext {
    private final DungeonPlan plan;
    private final BoundingBox area;
    private final int priority;
    private final long salt;

    public ModuleContext(DungeonPlan plan, BoundingBox area, int priority) {
        this.plan = plan;
        this.area = area;
        this.priority = priority;
        this.salt = 0x5DEECE66DL * (plan.kind().ordinal() + 1);
    }

    public DungeonPlan plan() {
        return plan;
    }

    /** The local box the sink keeps now (a chunk and its margin). */
    public BoundingBox area() {
        return area;
    }

    /** The element's priority: pass it to the sink, or more to win over the element's own voxels. */
    public int priority() {
        return priority;
    }

    /** A random of this local position: the same in every call, chunk and world. */
    public RandomSource random(int x, int y, int z) {
        return new XoroshiroRandomSource(Mth.getSeed(x, y, z) ^ salt);
    }
}
