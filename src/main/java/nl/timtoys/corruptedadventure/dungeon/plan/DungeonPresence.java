package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.server.level.ServerLevel;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

/**
 * Whether this world's temple of a kind was generated with its dungeon: an older world, or one generated before the
 * blueprint existed, has none, and then the dungeon runtime stays off.
 * <p>
 * Contract stub (D1·0): always false until the engine core (D1) looks in the structure start.
 */
public final class DungeonPresence {
    private DungeonPresence() {
    }

    public static boolean isGenerated(ServerLevel overworld, WardenKind kind) {
        return false;
    }
}
