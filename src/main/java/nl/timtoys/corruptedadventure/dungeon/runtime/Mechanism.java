package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.server.level.ServerLevel;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;

/** One type of {@link MechanismSpec}: puts its blocks in the open or closed state. Server thread. */
public interface Mechanism {
    /**
     * @param instant without sounds or animation (after loading, at a reset); applying the same state twice changes
     *                nothing
     */
    void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant);
}
