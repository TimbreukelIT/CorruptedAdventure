package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * How dungeon blocks speak to the runtime: a hearth used, a lamp lit. Contract stub (D1·0): a no-op until the runtime
 * (D4) passes the signal to the dungeon round {@code pos}.
 */
public final class DungeonSignals {
    private DungeonSignals() {
    }

    public static void fire(ServerLevel level, BlockPos pos, String signal, @Nullable ServerPlayer by) {
    }
}
