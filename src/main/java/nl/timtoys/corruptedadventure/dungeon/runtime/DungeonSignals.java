package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * How dungeon blocks speak to the runtime: a hearth used, a lamp lit. The signal goes to the running dungeon whose
 * bounds hold {@code pos} (its systems, and the hearths for {@link Hearths#SIGNAL}); outside every dungeon nothing
 * happens.
 */
public final class DungeonSignals {
    private DungeonSignals() {
    }

    public static void fire(ServerLevel level, BlockPos pos, String signal, @Nullable ServerPlayer by) {
        Dungeons dungeons = Dungeons.existing(level);
        DungeonInstance dungeon = dungeons == null ? null : dungeons.at(pos);
        if (dungeon != null) {
            dungeon.signal(pos, signal, by);
        }
    }
}
