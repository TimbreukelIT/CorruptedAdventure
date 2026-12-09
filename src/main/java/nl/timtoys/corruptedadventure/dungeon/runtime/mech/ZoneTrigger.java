package nl.timtoys.corruptedadventure.dungeon.runtime.mech;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanism;

import java.util.List;

/**
 * {@code zone}: the first player in the box sets {@code zone.<id>} (the running dungeon looks every tick). Changes no
 * blocks itself; other mechanisms open on the flag.
 */
public final class ZoneTrigger implements Mechanism {
    public static final String TYPE = "zone";

    @Override
    public void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant) {
    }

    /** Someone (not a spectator) stands in the world box. */
    public static boolean entered(BoundingBox box, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (!player.isSpectator() && player.isAlive() && box.isInside(player.blockPosition())) {
                return true;
            }
        }
        return false;
    }
}
