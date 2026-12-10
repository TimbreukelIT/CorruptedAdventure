package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;

import java.util.List;

/** What the systems of a dungeon see of it: its {@link DungeonInstance}. */
final class ContextImpl implements DungeonContext {
    private final DungeonInstance instance;

    ContextImpl(DungeonInstance instance) {
        this.instance = instance;
    }

    @Override
    public ServerLevel level() {
        return instance.level();
    }

    @Override
    public DungeonPlan plan() {
        return instance.plan();
    }

    @Override
    public boolean flag(String id) {
        return instance.flag(id);
    }

    @Override
    public void setFlag(String id, boolean on, boolean permanent) {
        instance.setFlag(id, on, permanent);
    }

    @Override
    public float value(String key) {
        return instance.value(key);
    }

    @Override
    public void setValue(String key, float v) {
        instance.setValue(key, v);
    }

    @Override
    public List<ServerPlayer> playersIn(String section) {
        return instance.playersIn(section);
    }

    @Override
    public int peakPlayers(String section) {
        return instance.peakPlayers(section);
    }

    @Override
    public void holdChunks(String owner, boolean hold) {
        DungeonTickets.hold(instance, owner, hold);
    }

    @Override
    public void markDirty() {
        instance.markDirty();
    }
}
