package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The state of one encounter in a running dungeon: IDLE until a player in its trigger sees a spawn point, ACTIVE through
 * its waves, CLEARED when the last mob of the last wave fell. The players it is sized for only grow during a run (the
 * most that were in its section at once). Its mobs are known by UUID (with where they were last seen, so a mob that is
 * gone can be told from one in an unloaded chunk); they are persistent and never despawn by themselves.
 */
final class EncounterRun {
    enum Status { IDLE, ACTIVE, CLEARED }

    Status status = Status.IDLE;
    /** The wave being fought, from 0. */
    int wave;
    /** Mobs of this wave that stood up so far (statues woken included). */
    int waveSpawned;
    /** Mobs of the whole run so far (the cap of {@code maxPerRun}). */
    int spawned;
    /** The most players the run was sized for; never drops until the reset. */
    int peak;
    /** Ticks waited after a wave fell, before the next one comes. */
    int delay;
    /** Mobs fighting (or about to), by UUID. */
    final Set<UUID> alive = new LinkedHashSet<>();
    /** Mobs standing as statues until the run starts; also in {@link #alive}. */
    final Set<UUID> dormant = new LinkedHashSet<>();
    /** Mobs called in by a summoner (not of a wave); also in {@link #alive}. */
    final Set<UUID> summoned = new LinkedHashSet<>();
    /** Where each mob was last seen (its block), and where it stood up. */
    final Map<UUID, BlockPos> lastSeen = new LinkedHashMap<>();
    final Map<UUID, BlockPos> home = new LinkedHashMap<>();

    // Not saved.
    final Map<UUID, Integer> misses = new HashMap<>();
    /** Ticks left of the omen before a burst stands up; -1 = none. */
    int omen = -1;
    /** Where the omen gathers: the spawn points of the burst. */
    final List<BlockPos> omenAt = new ArrayList<>();
    /** The omen wakes the statues instead of (or besides) new mobs. */
    boolean omenWakes;
    /** Chunk tickets asked for since the last load. */
    boolean held;

    boolean owns(UUID uuid) {
        return alive.contains(uuid);
    }

    /** Ready for the next start: nothing alive, nothing counted. */
    void clear() {
        status = Status.IDLE;
        wave = 0;
        waveSpawned = 0;
        spawned = 0;
        peak = 0;
        delay = 0;
        alive.clear();
        dormant.clear();
        summoned.clear();
        lastSeen.clear();
        home.clear();
        misses.clear();
        omen = -1;
        omenAt.clear();
        omenWakes = false;
        held = false;
    }

    void forget(UUID uuid) {
        alive.remove(uuid);
        dormant.remove(uuid);
        summoned.remove(uuid);
        lastSeen.remove(uuid);
        home.remove(uuid);
        misses.remove(uuid);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("status", status.name());
        tag.putInt("wave", wave);
        tag.putInt("waveSpawned", waveSpawned);
        tag.putInt("spawned", spawned);
        tag.putInt("peak", peak);
        tag.putInt("delay", delay);
        ListTag mobs = new ListTag();
        for (UUID uuid : alive) {
            CompoundTag mob = new CompoundTag();
            mob.putUUID("id", uuid);
            mob.putBoolean("dormant", dormant.contains(uuid));
            mob.putBoolean("summoned", summoned.contains(uuid));
            BlockPos seen = lastSeen.get(uuid);
            if (seen != null) {
                mob.put("seen", NbtUtils.writeBlockPos(seen));
            }
            BlockPos from = home.get(uuid);
            if (from != null) {
                mob.put("home", NbtUtils.writeBlockPos(from));
            }
            mobs.add(mob);
        }
        tag.put("mobs", mobs);
        return tag;
    }

    static EncounterRun load(CompoundTag tag) {
        EncounterRun run = new EncounterRun();
        try {
            run.status = Status.valueOf(tag.getString("status"));
        } catch (IllegalArgumentException unknown) {
            run.status = Status.IDLE;
        }
        run.wave = tag.getInt("wave");
        run.waveSpawned = tag.getInt("waveSpawned");
        run.spawned = tag.getInt("spawned");
        run.peak = tag.getInt("peak");
        run.delay = tag.getInt("delay");
        for (Tag element : tag.getList("mobs", Tag.TAG_COMPOUND)) {
            CompoundTag mob = (CompoundTag) element;
            if (!mob.hasUUID("id")) {
                continue;
            }
            UUID uuid = mob.getUUID("id");
            run.alive.add(uuid);
            if (mob.getBoolean("dormant")) {
                run.dormant.add(uuid);
            }
            if (mob.getBoolean("summoned")) {
                run.summoned.add(uuid);
            }
            NbtUtils.readBlockPos(mob, "seen").ifPresent(pos -> run.lastSeen.put(uuid, pos));
            NbtUtils.readBlockPos(mob, "home").ifPresent(pos -> run.home.put(uuid, pos));
        }
        return run;
    }
}
