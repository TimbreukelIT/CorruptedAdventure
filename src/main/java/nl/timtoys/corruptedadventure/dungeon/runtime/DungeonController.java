package nl.timtoys.corruptedadventure.dungeon.runtime;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import org.slf4j.Logger;

/**
 * Drives the dungeons of the overworld: every {@link DungeonInstance#PRESENCE_TICKS} who is near each one (and the
 * checkpoints of players far away); every tick only the dungeons with someone near or work left (a restore, a falling
 * floor, held chunks). Nobody near = nothing but the presence check.
 */
final class DungeonController {
    private static final Logger LOGGER = LogUtils.getLogger();
    /** Once a minute a debug line with its cost per tick (D8: budget 0.5 ms active, about 0 with nobody near). */
    private static final int REPORT_TICKS = 1200;
    /** A tick that costs more than a whole server tick gets a debug line of its own. */
    private static final long SLOW_NANOS = 50_000_000L;

    private static long activeNanos;
    private static int activeTicks;
    private static long idleNanos;
    private static int idleTicks;
    private static long worstNanos;

    private DungeonController() {
    }

    static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD) {
            return;
        }
        long start = System.nanoTime();
        Dungeons dungeons = Dungeons.of(level);
        long now = level.getGameTime();
        if (now % DungeonInstance.PRESENCE_TICKS == 0) {
            dungeons.resolveNear(now);
            for (DungeonInstance dungeon : dungeons.snapshot()) {
                dungeon.presence(now);
            }
            Hearths.checkAway(level, dungeons, now);
        }
        long lookedUp = System.nanoTime();
        boolean active = false;
        for (DungeonInstance dungeon : dungeons.all()) {
            if (dungeon.isActive()) {
                dungeon.tick();
                active = true;
            }
        }
        long nanos = System.nanoTime() - start;
        if (nanos > SLOW_NANOS && LOGGER.isDebugEnabled()) {
            LOGGER.debug("dungeon controller: slow tick {} ms (lookup and presence {} ms, dungeons {} ms)",
                    nanos / 1_000_000, (lookedUp - start) / 1_000_000, (start + nanos - lookedUp) / 1_000_000);
        }
        measure(nanos, active, now);
    }

    private static void measure(long nanos, boolean active, long now) {
        if (active) {
            activeNanos += nanos;
            activeTicks++;
            worstNanos = Math.max(worstNanos, nanos);
        } else {
            idleNanos += nanos;
            idleTicks++;
        }
        if (now % REPORT_TICKS == 0) {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("dungeon controller: active {} us/tick ({} ticks, max {} us), idle {} ns/tick ({} ticks)",
                        activeTicks == 0 ? 0 : activeNanos / 1000 / activeTicks, activeTicks, worstNanos / 1000,
                        idleTicks == 0 ? 0 : idleNanos / idleTicks, idleTicks);
            }
            activeNanos = 0L;
            activeTicks = 0;
            idleNanos = 0L;
            idleTicks = 0;
            worstNanos = 0L;
        }
    }
}
