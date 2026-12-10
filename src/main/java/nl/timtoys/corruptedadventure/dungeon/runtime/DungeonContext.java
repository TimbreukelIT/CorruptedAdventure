package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;

import java.util.List;

/**
 * What a {@link DungeonSystem} sees of its running dungeon: the shared state (flags and values) and who is where.
 * Server thread only.
 */
public interface DungeonContext {
    ServerLevel level();

    DungeonPlan plan();

    boolean flag(String id);

    /** A permanent flag survives every reset; a transient one falls back when its section is reset. */
    void setFlag(String id, boolean on, boolean permanent);

    float value(String key);

    void setValue(String key, float v);

    List<ServerPlayer> playersIn(String section);

    /** The most players that were in the section at once since its last reset. */
    int peakPlayers(String section);

    /** Keeps the chunks of the active sections loaded for {@code owner}, or lets them go. */
    void holdChunks(String owner, boolean hold);

    /**
     * The dungeon is saved again ({@link DungeonSystem#save}): a system whose own saved state changed without a flag or
     * value changing calls this, or the change is lost at the next stop. Flags and values mark it themselves.
     */
    default void markDirty() {
    }
}
