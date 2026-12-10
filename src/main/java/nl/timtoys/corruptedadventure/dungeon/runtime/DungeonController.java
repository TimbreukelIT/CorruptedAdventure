package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/**
 * Drives the dungeons of the overworld: every {@link DungeonInstance#PRESENCE_TICKS} who is near each one (and the
 * checkpoints of players far away); every tick only the dungeons with someone near or work left (a restore, a falling
 * floor, held chunks). Nobody near = nothing but the presence check.
 */
final class DungeonController {
    private DungeonController() {
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        Dungeons dungeons = Dungeons.of(level);
        long now = level.getGameTime();
        if (now % DungeonInstance.PRESENCE_TICKS == 0) {
            dungeons.resolveNear(now);
            for (DungeonInstance dungeon : dungeons.snapshot()) {
                dungeon.presence(now);
            }
            Hearths.checkAway(level, dungeons, now);
        }
        for (DungeonInstance dungeon : dungeons.all()) {
            if (dungeon.isActive()) {
                dungeon.tick();
            }
        }
    }
}
