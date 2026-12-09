package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.entity.warden.arena.ArenaSnapshot;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * One section of a running dungeon: who is in it, and its restore boxes as they were when a player first came in after
 * the last reset ({@link ArenaSnapshot}), put back a bit per tick at the reset.
 */
public final class SectionSnapshot {
    private final SectionSpec spec;
    private final List<BoundingBox> zone;
    private final List<BoundingBox> restore;
    /** Entered since the last reset. */
    private boolean entered;
    @Nullable
    private ArenaSnapshot snapshot;
    private boolean restoring;
    private int peak;
    // Not saved.
    private final List<ServerPlayer> players = new ArrayList<>();

    SectionSnapshot(SectionSpec spec, WardenSite site) {
        this.spec = spec;
        this.zone = spec.zone().stream().map(site::world).toList();
        this.restore = spec.restore().stream().map(site::world).toList();
    }

    public String id() {
        return spec.id();
    }

    public boolean contains(BlockPos pos) {
        return inside(zone, pos);
    }

    boolean touches(BlockPos pos) {
        return inside(zone, pos) || inside(restore, pos);
    }

    private static boolean inside(List<BoundingBox> boxes, BlockPos pos) {
        for (BoundingBox box : boxes) {
            if (box.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    List<BoundingBox> zone() {
        return zone;
    }

    List<ServerPlayer> players() {
        return players;
    }

    int peak() {
        return peak;
    }

    boolean isEntered() {
        return entered;
    }

    boolean isRestoring() {
        return restoring;
    }

    /** A player is in it now: the first one after a reset saves the restore boxes. */
    void enter(ServerLevel level) {
        if (!entered) {
            entered = true;
            capture(level);
        }
        peak = Math.max(peak, players.size());
    }

    /** Saves the restore boxes unless they are saved already (before the runtime changes something here). */
    void capture(ServerLevel level) {
        if (snapshot == null && !restoring && !restore.isEmpty()) {
            snapshot = ArenaSnapshot.capture(level, restore);
        }
    }

    /** Starts putting the saved boxes back; the counts start over. */
    void reset() {
        entered = false;
        peak = 0;
        restoring = snapshot != null;
    }

    /** Puts back up to {@code maxChanges} blocks; true once everything is back (or nothing was to be put back). */
    boolean step(ServerLevel level, int maxChanges) {
        if (!restoring) {
            return true;
        }
        if (snapshot == null || snapshot.restore(level, maxChanges)) {
            snapshot = null;
            restoring = false;
            return true;
        }
        return false;
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("entered", entered);
        tag.putBoolean("restoring", restoring);
        tag.putInt("peak", peak);
        if (snapshot != null) {
            tag.put("snapshot", snapshot.save());
        }
        return tag;
    }

    void load(CompoundTag tag, HolderLookup.Provider registries) {
        entered = tag.getBoolean("entered");
        peak = tag.getInt("peak");
        snapshot = tag.contains("snapshot") ? ArenaSnapshot.load(tag.getCompound("snapshot"), registries) : null;
        restoring = tag.getBoolean("restoring") && snapshot != null;
    }
}
