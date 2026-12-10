package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.server.level.ServerPlayer;
import nl.timtoys.corruptedadventure.entity.warden.SealProgress;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;

/**
 * The dungeon reads its arena, never the other way round (the tested fight stays as it is): {@code arena.fight} while
 * the warden fights, {@code arena.idle} while it sleeps and its arena is whole again, {@code arena.won} (permanent) after
 * the first victory, and the value {@code arena.phase}. Safety net: a player in the dungeon who has broken this seal
 * means it was won (a victory while the dungeon slept, or before it existed).
 */
final class ArenaLink {
    private ArenaLink() {
    }

    static void update(DungeonInstance dungeon) {
        WardenArena arena = dungeon.arena();
        if (arena == null) {
            return;
        }
        WardenArena.Status status = arena.status();
        if (status != dungeon.arenaStatus()) {
            dungeon.arenaStatus(status);
            if (status == WardenArena.Status.VICTORY) {
                Hearths.forgetVictors(dungeon, arena);
            }
        }
        dungeon.setFlag(FlagLogic.ARENA_FIGHT, status == WardenArena.Status.FIGHT, false);
        dungeon.setFlag(FlagLogic.ARENA_IDLE, status == WardenArena.Status.IDLE && !arena.isRestoring(), false);
        if (status == WardenArena.Status.VICTORY && !dungeon.isPermanent(FlagLogic.ARENA_WON)) {
            dungeon.setFlag(FlagLogic.ARENA_WON, true, true);
        }
        SealWarden warden = status == WardenArena.Status.FIGHT ? arena.warden(dungeon.level()) : null;
        dungeon.setValue(FlagLogic.ARENA_PHASE, warden == null ? 0.0F : warden.phase());
        if (!dungeon.isPermanent(FlagLogic.ARENA_WON)) {
            for (ServerPlayer player : dungeon.inside()) {
                if (SealProgress.isBroken(player, dungeon.kind())) {
                    dungeon.setFlag(FlagLogic.ARENA_WON, true, true);
                    break;
                }
            }
        }
    }
}
