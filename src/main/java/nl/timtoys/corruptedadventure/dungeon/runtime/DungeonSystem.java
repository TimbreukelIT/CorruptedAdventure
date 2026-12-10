package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import org.jetbrains.annotations.Nullable;

/**
 * Behaviour of one boundary's dungeon (or of every dungeon) beyond the generic mechanisms: one instance per running
 * dungeon, server-side, with its own saved state.
 */
public interface DungeonSystem {
    String id();

    /** Only while players are near. */
    default void tick(DungeonContext c) {
    }

    default void onFlag(DungeonContext c, String flag, boolean on) {
    }

    /** A block or trigger in the dungeon spoke ({@link DungeonSignals#fire}). */
    default void onSignal(DungeonContext c, BlockPos pos, String signal, @Nullable ServerPlayer by) {
    }

    /** The section was empty long enough and is being put back. */
    default void reset(DungeonContext c, String section) {
    }

    /** Its own state; whenever that changes (and no flag or value with it), call {@link DungeonContext#markDirty}. */
    default CompoundTag save() {
        return new CompoundTag();
    }

    default void load(CompoundTag tag) {
    }

    // dungeons (D7): what lives only in memory (boss bars) is let go when the dungeon is closed.
    /** The dungeon is closed (removed, or reloaded as after a restart): let go of what is held outside the saved state. */
    default void close() {
    }
}
