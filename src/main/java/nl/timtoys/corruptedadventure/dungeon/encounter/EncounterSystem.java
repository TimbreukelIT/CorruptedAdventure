package nl.timtoys.corruptedadventure.dungeon.encounter;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonContext;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystem;
import nl.timtoys.corruptedadventure.dungeon.runtime.LoadedChunks;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonMob;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The fixed fights of every dungeon (decision 30, Trial Spawner pattern; D7): each {@link EncounterSpec} starts when a
 * player in its trigger sees one of its spawn points, then brings its waves. Every mob is announced by mist gathering at
 * its spawn point first ({@code omenTicks}); a wave is sized for the most players that were in the section at once
 * during the run (that number never drops), and comes in bursts as room frees up under the dungeon's cap of mobs at once.
 * The last mob of the last wave clears it: {@code encounter.<id>.cleared} and the spec's own flag come on (for good when
 * the spec is {@code once}, else until the section's reset). Chunk tickets are held only while it runs.
 * <p>
 * Reset (decision 34, the section was empty long enough): its mobs are removed and it is idle again, except a cleared
 * {@code once} encounter (the miniboss: once per world). Mobs of an earlier run that were in an unloaded chunk at the
 * reset are removed when they come back into a ticking dungeon. A mob that leaves the dungeon is called back to its post.
 * On Peaceful a {@code once} encounter that is not cleared waits, idle, for a higher difficulty.
 * <p>
 * Values for other systems and the state command: {@code encounter.<id>.state} (0 idle, 1 running, 2 cleared),
 * {@code .alive} and {@code .spawned}; they also mark the dungeon's saved data dirty whenever the run changes.
 */
public final class EncounterSystem implements DungeonSystem {
    public static final String ID = "encounters";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TRIGGER_TICKS = 5;
    private static final int POLL_TICKS = 5;
    private static final int SWEEP_TICKS = 40;
    private static final int BAR_TICKS = 5;
    /** Polls a mob must be missing from a ticking chunk before it counts as gone. */
    private static final int MISSES = 4;
    /** Blocks beyond the dungeon a mob may stray before it is called back. */
    private static final int LEASH = 3;
    /** Blocks round a miniboss within which its bar shows (besides the players in its section). */
    private static final double BAR_RANGE = 24.0;

    private final Map<String, EncounterRun> runs = new LinkedHashMap<>();
    private final Map<String, ServerBossEvent> bars = new HashMap<>();
    private boolean started;
    private long ticks;

    @Override
    public String id() {
        return ID;
    }

    // ------------------------------------------------------------------------------------------------ queries

    /** The dungeon a mob belongs to, as written into its mark: kind and site, so test dungeons have their own. */
    public static String key(DungeonPlan plan) {
        BlockPos origin = plan.site().origin();
        return plan.kind().getSerializedName() + "@" + origin.getX() + "," + origin.getY() + "," + origin.getZ();
    }

    public static String clearedFlag(String encounter) {
        return "encounter." + encounter + ".cleared";
    }

    public static String stateValue(String encounter) {
        return "encounter." + encounter + ".state";
    }

    /** 0 idle, 1 running, 2 cleared; for tests and tools. */
    public int state(String encounter) {
        EncounterRun run = runs.get(encounter);
        return run == null ? 0 : run.status.ordinal();
    }

    /** The mobs of a run by UUID (statues included); for tests and tools. */
    public Set<UUID> mobs(String encounter) {
        EncounterRun run = runs.get(encounter);
        return run == null ? Set.of() : Set.copyOf(run.alive);
    }

    public int wave(String encounter) {
        EncounterRun run = runs.get(encounter);
        return run == null ? 0 : run.wave;
    }

    public int spawned(String encounter) {
        EncounterRun run = runs.get(encounter);
        return run == null ? 0 : run.spawned;
    }

    public int players(String encounter) {
        EncounterRun run = runs.get(encounter);
        return run == null ? 0 : run.peak;
    }

    private EncounterRun run(String encounter) {
        return runs.computeIfAbsent(encounter, id -> new EncounterRun());
    }

    // ------------------------------------------------------------------------------------------------ tick

    @Override
    public void tick(DungeonContext c) {
        ticks++;
        if (!started) {
            started = true;
            reconcile(c);
        }
        for (EncounterSpec spec : c.plan().encounters()) {
            Optional<Roster> roster = Rosters.of(spec.roster());
            if (roster.isEmpty()) {
                continue;
            }
            EncounterRun run = run(spec.id());
            if (waitsOutPeace(c, spec, run)) {
                continue;
            }
            switch (run.status) {
                case IDLE -> {
                    if (roster.get().dormant()) {
                        placeStatues(c, spec, run, roster.get());
                    }
                    if (ticks % TRIGGER_TICKS == 0 && triggered(c, spec)) {
                        start(c, spec, run);
                    }
                }
                case ACTIVE -> fight(c, spec, run, roster.get());
                case CLEARED -> {
                }
            }
        }
        if (ticks % POLL_TICKS == 0) {
            poll(c);
        }
        if (ticks % SWEEP_TICKS == 0) {
            sweep(c);
        }
        if (ticks % BAR_TICKS == 0) {
            updateBars(c);
        }
        // A running fight changes what it saves (wave, wait, homes, where its mobs were last seen) without a flag or
        // a value to mark it; outside a fight every change goes through publish.
        for (EncounterRun run : runs.values()) {
            if (run.status == EncounterRun.Status.ACTIVE) {
                c.markDirty();
                break;
            }
        }
    }

    /**
     * After loading: a run whose encounter is no longer in the plan is dropped with its mobs (it would count against the
     * cap for ever); a {@code once} encounter whose flag is on is cleared; a running one asks for its tickets again.
     */
    private void reconcile(DungeonContext c) {
        Set<String> planned = new HashSet<>();
        c.plan().encounters().forEach(spec -> planned.add(spec.id()));
        runs.entrySet().removeIf(entry -> {
            if (planned.contains(entry.getKey())) {
                return false;
            }
            discard(c.level(), entry.getValue());
            return true;
        });
        for (EncounterSpec spec : c.plan().encounters()) {
            EncounterRun run = run(spec.id());
            if (spec.once() && c.flag(clearedFlag(spec.id())) && run.status != EncounterRun.Status.CLEARED) {
                discard(c.level(), run);
                run.clear();
                run.status = EncounterRun.Status.CLEARED;
            }
            publish(c, spec, run);
        }
    }

    /**
     * On Peaceful vanilla takes every monster away at once, which a fight would read as won. A {@code once} encounter (the
     * miniboss) is never lost to a setting (decision D8): it goes back to waiting, no statues, no start, until the
     * difficulty is higher. Other encounters still clear themselves there (D7).
     */
    private boolean waitsOutPeace(DungeonContext c, EncounterSpec spec, EncounterRun run) {
        if (!spec.once() || run.status == EncounterRun.Status.CLEARED || c.level().getDifficulty() != Difficulty.PEACEFUL) {
            return false;
        }
        if (run.status == EncounterRun.Status.ACTIVE || !run.alive.isEmpty()) {
            idle(c, spec, run);
        }
        return true;
    }

    private static boolean triggered(DungeonContext c, EncounterSpec spec) {
        WardenSite site = c.plan().site();
        BoundingBox trigger = site.world(spec.trigger());
        for (ServerPlayer player : c.level().players()) {
            if (fighter(player) && trigger.isInside(player.blockPosition()) && seesASpawnPoint(c.level(), player, site, spec)) {
                return true;
            }
        }
        return false;
    }

    /** Players who count: alive, not watching in creative or spectator mode. */
    static boolean fighter(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private static boolean seesASpawnPoint(ServerLevel level, ServerPlayer player, WardenSite site, EncounterSpec spec) {
        Vec3 eye = player.getEyePosition();
        for (BlockPos local : spec.spawns()) {
            Vec3 chest = Vec3.atCenterOf(site.world(local).above());
            if (level.clip(new ClipContext(eye, chest, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType()
                    == HitResult.Type.MISS) {
                return true;
            }
        }
        return false;
    }

    private void start(DungeonContext c, EncounterSpec spec, EncounterRun run) {
        run.status = EncounterRun.Status.ACTIVE;
        run.wave = 0;
        run.waveSpawned = 0;
        run.spawned = 0;
        run.delay = 0;
        run.peak = Math.max(1, players(c, spec));
        hold(c, spec, run, true);
        EncounterEffects.started(c.level(), worldSpawns(c, spec));
        publish(c, spec, run);
    }

    /** The players a run is sized for now: the most in its section at once, or those in its trigger. */
    private static int players(DungeonContext c, EncounterSpec spec) {
        BoundingBox trigger = c.plan().site().world(spec.trigger());
        int inTrigger = 0;
        for (ServerPlayer player : c.level().players()) {
            if (fighter(player) && trigger.isInside(player.blockPosition())) {
                inTrigger++;
            }
        }
        return Math.max(c.peakPlayers(spec.section()), inTrigger);
    }

    private void fight(DungeonContext c, EncounterSpec spec, EncounterRun run, Roster roster) {
        ServerLevel level = c.level();
        if (spec.spawns().isEmpty()) {
            clear(c, spec, run);
            return;
        }
        if (!run.held) {
            hold(c, spec, run, true);
        }
        run.peak = Math.max(run.peak, players(c, spec));
        if (run.omen >= 0) {
            tickOmen(c, spec, run, roster);
            return;
        }
        int size = roster.size(spec.spawns().size(), run.wave, run.peak);
        int maxPerRun = ServerConfig.DUNGEON_ENCOUNTERS.maxPerRun.get();
        if (!run.dormant.isEmpty()) {
            // The statues are the start of the first wave.
            beginOmen(run, List.copyOf(statueHomes(run)), true);
            return;
        }
        if (run.waveSpawned >= size || run.spawned >= maxPerRun) {
            if (!run.alive.isEmpty()) {
                return;
            }
            if (run.wave + 1 >= Math.max(1, spec.waves()) || run.spawned >= maxPerRun) {
                clear(c, spec, run);
            } else if (++run.delay >= ServerConfig.DUNGEON_ENCOUNTERS.waveDelayTicks.get()) {
                run.wave++;
                run.waveSpawned = 0;
                run.delay = 0;
                hold(c, spec, run, true);
                publish(c, spec, run);
            }
            return;
        }
        int room = EncounterScaling.aliveCap(run.peak) - aliveInDungeon();
        int burst = EncounterScaling.burst(size, run.waveSpawned, run.spawned, maxPerRun, room);
        if (burst <= 0) {
            return;
        }
        List<BlockPos> points = new ArrayList<>();
        List<BlockPos> spawns = worldSpawns(c, spec);
        for (int i = 0; i < burst; i++) {
            BlockPos point = spawns.get((run.waveSpawned + i) % spawns.size());
            if (LoadedChunks.has(level, point)) {
                points.add(point);
            }
        }
        if (!points.isEmpty()) {
            beginOmen(run, points, false);
        }
    }

    private static List<BlockPos> statueHomes(EncounterRun run) {
        List<BlockPos> homes = new ArrayList<>();
        for (UUID uuid : run.dormant) {
            BlockPos home = run.home.get(uuid);
            if (home != null) {
                homes.add(home);
            }
        }
        return homes;
    }

    private static void beginOmen(EncounterRun run, List<BlockPos> points, boolean wakes) {
        run.omen = ServerConfig.DUNGEON_ENCOUNTERS.omenTicks.get();
        run.omenAt.clear();
        run.omenAt.addAll(points);
        run.omenWakes = wakes;
    }

    private void tickOmen(DungeonContext c, EncounterSpec spec, EncounterRun run, Roster roster) {
        ServerLevel level = c.level();
        int total = ServerConfig.DUNGEON_ENCOUNTERS.omenTicks.get();
        if (run.omen > 0) {
            if (run.omenWakes) {
                for (UUID uuid : run.dormant) {
                    if (level.getEntity(uuid) instanceof Mob statue) {
                        EncounterEffects.waking(level, statue, run.omen, total);
                    }
                }
            } else {
                for (BlockPos point : run.omenAt) {
                    EncounterEffects.omen(level, point, run.omen, total);
                }
            }
            run.omen--;
            return;
        }
        run.omen = -1;
        if (run.omenWakes) {
            wake(c, spec, run);
        } else {
            for (BlockPos point : run.omenAt) {
                spawn(c, spec, run, roster, point, false);
            }
        }
        run.omenAt.clear();
        run.omenWakes = false;
        publish(c, spec, run);
    }

    private void wake(DungeonContext c, EncounterSpec spec, EncounterRun run) {
        ServerLevel level = c.level();
        for (UUID uuid : List.copyOf(run.dormant)) {
            run.dormant.remove(uuid);
            if (level.getEntity(uuid) instanceof Mob statue && statue.isAlive()) {
                statue.setNoAi(false);
                statue.setInvulnerable(false);
                statue.setSilent(false);
                target(c, spec, statue);
                EncounterEffects.woke(level, statue);
            } else {
                // Not here to wake: a mob of the wave stands up in its place instead.
                run.forget(uuid);
                continue;
            }
            run.waveSpawned++;
            run.spawned++;
        }
    }

    /** One mob of the roster at a spawn point: marked, counted, then added (its goals come with the join). */
    @Nullable
    private Mob spawn(DungeonContext c, EncounterSpec spec, EncounterRun run, Roster roster, BlockPos point, boolean statue) {
        ServerLevel level = c.level();
        if (!LoadedChunks.has(level, point)) {
            return null;
        }
        Vec3 at = Vec3.atBottomCenterOf(point);
        Vec3 towards = Vec3.atCenterOf(c.plan().site().world(spec.trigger()).getCenter());
        float yaw = (float) (Mth.atan2(towards.z - at.z, towards.x - at.x) * Mth.RAD_TO_DEG) - 90.0F;
        Mob mob = roster.create(level, at, yaw, run.wave, Math.max(1, run.peak));
        if (mob == null) {
            LOGGER.warn("Encounter {}: roster {} made no mob", spec.id(), spec.roster());
            return null;
        }
        DungeonMob.mark(mob, new DungeonMob.Mark(key(c.plan()), spec.id(), spec.roster()));
        UUID uuid = mob.getUUID();
        run.alive.add(uuid);
        run.home.put(uuid, point);
        run.lastSeen.put(uuid, point);
        if (statue) {
            run.dormant.add(uuid);
            mob.setNoAi(true);
            mob.setInvulnerable(true);
            mob.setSilent(true);
        }
        if (!level.addFreshEntity(mob)) {
            run.forget(uuid);
            return null;
        }
        if (!statue) {
            run.waveSpawned++;
            run.spawned++;
            target(c, spec, mob);
            EncounterEffects.spawned(level, mob);
        }
        return mob;
    }

    /** No one to fight: no target, a dead one, or a player who no longer counts. */
    private static boolean lost(Mob mob) {
        LivingEntity target = mob.getTarget();
        return target == null || !target.isAlive() || target instanceof ServerPlayer player && !fighter(player);
    }

    /** The nearest fighter in the section (or the trigger) is its target: at the start, and whenever it lost one. */
    private static void target(DungeonContext c, EncounterSpec spec, Mob mob) {
        ServerPlayer nearest = null;
        double best = Double.MAX_VALUE;
        List<ServerPlayer> candidates = new ArrayList<>(c.playersIn(spec.section()));
        BoundingBox trigger = c.plan().site().world(spec.trigger());
        for (ServerPlayer player : c.level().players()) {
            if (trigger.isInside(player.blockPosition()) && !candidates.contains(player)) {
                candidates.add(player);
            }
        }
        for (ServerPlayer player : candidates) {
            double distance = player.distanceToSqr(mob);
            if (fighter(player) && distance < best) {
                best = distance;
                nearest = player;
            }
        }
        if (nearest != null) {
            mob.setTarget(nearest);
        }
    }

    /** Statues of a dormant roster stand at their spawn points while the encounter waits (once their chunks are there). */
    private void placeStatues(DungeonContext c, EncounterSpec spec, EncounterRun run, Roster roster) {
        if (!run.alive.isEmpty() || ticks % TRIGGER_TICKS != 1) {
            return;
        }
        List<BlockPos> spawns = worldSpawns(c, spec);
        for (BlockPos point : spawns) {
            if (!LoadedChunks.has(c.level(), point)) {
                return;
            }
        }
        int statues = Math.min(spawns.size(), roster.size(spawns.size(), 0, 1));
        for (int i = 0; i < statues; i++) {
            spawn(c, spec, run, roster, spawns.get(i), true);
        }
        publish(c, spec, run);
    }

    private void clear(DungeonContext c, EncounterSpec spec, EncounterRun run) {
        run.status = EncounterRun.Status.CLEARED;
        run.omen = -1;
        run.omenAt.clear();
        hold(c, spec, run, false);
        closeBar(spec.id());
        publish(c, spec, run);
        EncounterEffects.cleared(c.level(), c.plan().site().world(spec.trigger()).getCenter().getCenter());
        c.setFlag(clearedFlag(spec.id()), true, spec.once());
        if (spec.setsFlag() != null) {
            c.setFlag(spec.setsFlag(), true, spec.once());
        }
    }

    private static void hold(DungeonContext c, EncounterSpec spec, EncounterRun run, boolean hold) {
        c.holdChunks("encounter." + spec.id(), hold);
        run.held = hold;
    }

    // ------------------------------------------------------------------------------------------------ mobs

    private int aliveInDungeon() {
        int alive = 0;
        for (EncounterRun run : runs.values()) {
            if (run.status == EncounterRun.Status.ACTIVE) {
                // Those still gathering in an omen count already.
                alive += run.alive.size() - run.dormant.size() + (run.omenWakes ? 0 : run.omenAt.size());
            }
        }
        return alive;
    }

    /** Who is still there: the dead and the removed are forgotten, one that strayed out of the dungeon goes back. */
    private void poll(DungeonContext c) {
        ServerLevel level = c.level();
        BoundingBox leash = c.plan().site().world(c.plan().bounds()).inflatedBy(LEASH);
        for (EncounterSpec spec : c.plan().encounters()) {
            EncounterRun run = runs.get(spec.id());
            if (run == null || run.alive.isEmpty()) {
                continue;
            }
            boolean changed = false;
            for (UUID uuid : List.copyOf(run.alive)) {
                Entity entity = level.getEntity(uuid);
                if (entity instanceof Mob mob && mob.isAlive()) {
                    run.misses.remove(uuid);
                    run.lastSeen.put(uuid, mob.blockPosition());
                    if (!leash.isInside(mob.blockPosition())) {
                        callBack(level, run, mob);
                    }
                    if (run.status == EncounterRun.Status.ACTIVE && !run.dormant.contains(uuid) && lost(mob)) {
                        // Out of sight too long for the vanilla target goal: the fight still knows where its players are.
                        target(c, spec, mob);
                    }
                    int asked = DungeonMob.takeSummons(mob);
                    if (asked > 0 && run.status == EncounterRun.Status.ACTIVE && !run.summoned.contains(uuid)) {
                        changed |= summon(c, spec, run, mob, asked);
                    }
                    continue;
                }
                if (entity == null) {
                    // Missing: gone only if the chunk it was last seen in is ticking with its entities loaded (else it
                    // is merely unloaded, or its entities are still on their way from disk after a login or restart).
                    BlockPos seen = run.lastSeen.get(uuid);
                    if (seen != null && (!level.isPositionEntityTicking(seen)
                            || !level.areEntitiesLoaded(ChunkPos.asLong(seen)))) {
                        run.misses.remove(uuid);
                        continue;
                    }
                    if (run.misses.merge(uuid, 1, Integer::sum) < MISSES) {
                        continue;
                    }
                }
                run.forget(uuid);
                changed = true;
            }
            changed |= fadeSummons(level, run);
            if (changed) {
                publish(c, spec, run);
            }
        }
    }

    /**
     * Mobs of the summoner's roster called in round it (not of a wave): as many as the caps leave room for, on free
     * ground in the dungeon, each with the nearest fighter as its target.
     */
    private boolean summon(DungeonContext c, EncounterSpec spec, EncounterRun run, Mob summoner, int asked) {
        ServerLevel level = c.level();
        Roster summoning = Rosters.of(spec.roster()).orElse(null);
        String id = summoning == null ? null : summoning.summons();
        Roster called = id == null ? null : Rosters.of(id).orElse(null);
        if (called == null) {
            return false;
        }
        int room = EncounterScaling.aliveCap(run.peak) - aliveInDungeon();
        // Mobs gathering in an omen are already promised to the run's cap too.
        int promised = run.spawned + (run.omenWakes ? 0 : run.omenAt.size());
        int count = EncounterScaling.burst(asked, 0, promised, ServerConfig.DUNGEON_ENCOUNTERS.maxPerRun.get(), room);
        BoundingBox bounds = c.plan().site().world(c.plan().bounds());
        List<BlockPos> taken = new ArrayList<>();
        boolean any = false;
        for (int i = 0; i < count; i++) {
            Mob mob = called.create(level, summoner.position(), summoner.getYRot(), run.wave, Math.max(1, run.peak));
            if (mob == null) {
                break;
            }
            Vec3 at = SummonSpots.find(level, mob, summoner, bounds, taken);
            if (at == null) {
                LOGGER.debug("Encounter {}: no free spot round {} for a summon", spec.id(), summoner.blockPosition());
                break;
            }
            BlockPos spot = BlockPos.containing(at);
            taken.add(spot);
            float yaw = (float) (Mth.atan2(at.z - summoner.getZ(), at.x - summoner.getX()) * Mth.RAD_TO_DEG) - 90.0F;
            mob.moveTo(at.x, at.y, at.z, yaw, 0.0F);
            mob.setYHeadRot(yaw);
            mob.setYBodyRot(yaw);
            DungeonMob.mark(mob, new DungeonMob.Mark(key(c.plan()), spec.id(), id));
            UUID uuid = mob.getUUID();
            run.alive.add(uuid);
            run.summoned.add(uuid);
            run.home.put(uuid, spot);
            run.lastSeen.put(uuid, spot);
            if (!level.addFreshEntity(mob)) {
                run.forget(uuid);
                continue;
            }
            run.spawned++;
            target(c, spec, mob);
            EncounterEffects.summoned(level, mob);
            any = true;
        }
        return any;
    }

    /** Summons last as long as one who can call them: with no summoner of the run left, they fade into mist. */
    private static boolean fadeSummons(ServerLevel level, EncounterRun run) {
        if (run.summoned.isEmpty()) {
            return false;
        }
        for (UUID uuid : run.alive) {
            if (!run.summoned.contains(uuid) && !run.dormant.contains(uuid)) {
                return false;
            }
        }
        for (UUID uuid : List.copyOf(run.summoned)) {
            if (level.getEntity(uuid) instanceof Mob mob) {
                EncounterEffects.faded(level, mob);
                mob.discard();
            }
            run.forget(uuid);
        }
        return true;
    }

    private static void callBack(ServerLevel level, EncounterRun run, Mob mob) {
        BlockPos home = run.home.get(mob.getUUID());
        if (home == null) {
            return;
        }
        Vec3 from = mob.position();
        Vec3 to = Vec3.atBottomCenterOf(home);
        mob.setTarget(null);
        mob.getNavigation().stop();
        mob.teleportTo(to.x, to.y, to.z);
        mob.setDeltaMovement(Vec3.ZERO);
        mob.resetFallDistance();
        EncounterEffects.leashed(level, from, to);
    }

    /** Mobs of this dungeon that no run knows (left over from a reset while their chunk was unloaded) are removed. */
    private void sweep(DungeonContext c) {
        String key = key(c.plan());
        BoundingBox bounds = c.plan().site().world(c.plan().bounds()).inflatedBy(LEASH);
        Set<UUID> known = new HashSet<>();
        runs.values().forEach(run -> known.addAll(run.alive));
        List<Mob> strays = c.level().getEntitiesOfClass(Mob.class, AABB.of(bounds), mob -> {
            DungeonMob.Mark mark = DungeonMob.mark(mob);
            return mark != null && mark.dungeon().equals(key) && !known.contains(mob.getUUID());
        });
        strays.forEach(Entity::discard);
    }

    private static void discard(ServerLevel level, EncounterRun run) {
        for (UUID uuid : run.alive) {
            Entity entity = level.getEntity(uuid);
            if (entity != null) {
                entity.discard();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ reset

    @Override
    public void reset(DungeonContext c, String section) {
        for (EncounterSpec spec : c.plan().encounters()) {
            if (!spec.section().equals(section)) {
                continue;
            }
            EncounterRun run = runs.get(spec.id());
            if (run == null || spec.once() && run.status == EncounterRun.Status.CLEARED) {
                continue;
            }
            idle(c, spec, run);
        }
    }

    /** Back to waiting: its mobs go, so do its tickets and its bar; nothing counted. */
    private void idle(DungeonContext c, EncounterSpec spec, EncounterRun run) {
        discard(c.level(), run);
        if (run.held) {
            hold(c, spec, run, false);
        }
        closeBar(spec.id());
        run.clear();
        publish(c, spec, run);
    }

    // ------------------------------------------------------------------------------------------------ boss bar

    private void updateBars(DungeonContext c) {
        ServerLevel level = c.level();
        for (EncounterSpec spec : c.plan().encounters()) {
            EncounterRun run = runs.get(spec.id());
            Roster roster = Rosters.of(spec.roster()).orElse(null);
            Component title = roster == null ? null : roster.bossTitle();
            LivingEntity boss = run == null || run.status != EncounterRun.Status.ACTIVE || title == null ? null : boss(level, run);
            if (boss == null) {
                closeBar(spec.id());
                continue;
            }
            ServerBossEvent bar = bars.computeIfAbsent(spec.id(),
                    id -> new ServerBossEvent(title, roster.bossColor(), BossEvent.BossBarOverlay.PROGRESS));
            bar.setProgress(Mth.clamp(boss.getHealth() / boss.getMaxHealth(), 0.0F, 1.0F));
            Set<ServerPlayer> watch = new HashSet<>();
            for (ServerPlayer player : c.playersIn(spec.section())) {
                if (!player.isSpectator()) {
                    watch.add(player);
                }
            }
            for (ServerPlayer player : level.players()) {
                if (!player.isSpectator() && player.distanceTo(boss) <= BAR_RANGE) {
                    watch.add(player);
                }
            }
            for (ServerPlayer player : List.copyOf(bar.getPlayers())) {
                if (!watch.contains(player)) {
                    bar.removePlayer(player);
                }
            }
            watch.forEach(bar::addPlayer);
        }
    }

    @Nullable
    private static LivingEntity boss(ServerLevel level, EncounterRun run) {
        for (UUID uuid : run.alive) {
            if (!run.dormant.contains(uuid) && !run.summoned.contains(uuid)
                    && level.getEntity(uuid) instanceof LivingEntity living && living.isAlive()) {
                return living;
            }
        }
        return null;
    }

    private void closeBar(String encounter) {
        ServerBossEvent bar = bars.remove(encounter);
        if (bar != null) {
            bar.removeAllPlayers();
        }
    }

    /** Who sees the boss bar of an encounter now; for tests. */
    public List<ServerPlayer> barPlayers(String encounter) {
        ServerBossEvent bar = bars.get(encounter);
        return bar == null ? List.of() : List.copyOf(bar.getPlayers());
    }

    /** How full the boss bar of an encounter is, or -1 without one; for tests. */
    public float barProgress(String encounter) {
        ServerBossEvent bar = bars.get(encounter);
        return bar == null ? -1.0F : bar.getProgress();
    }

    /** Takes every boss bar off the screens. */
    public void closeBars() {
        List.copyOf(bars.keySet()).forEach(this::closeBar);
    }

    /** The dungeon is removed or reloaded: its bars go (a reloaded test dungeon keeps this system and makes them anew). */
    @Override
    public void close() {
        closeBars();
    }

    // ------------------------------------------------------------------------------------------------ state

    private static List<BlockPos> worldSpawns(DungeonContext c, EncounterSpec spec) {
        WardenSite site = c.plan().site();
        return spec.spawns().stream().map(site::world).toList();
    }

    /** The run's values, and a dirty mark on the dungeon's saved data. */
    private static void publish(DungeonContext c, EncounterSpec spec, EncounterRun run) {
        // Also when no value changes (statues placed or forgotten while idle).
        c.markDirty();
        c.setValue(stateValue(spec.id()), run.status.ordinal());
        c.setValue("encounter." + spec.id() + ".alive", run.alive.size() - run.dormant.size());
        c.setValue("encounter." + spec.id() + ".spawned", run.spawned);
    }

    @Override
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        runs.forEach((id, run) -> tag.put(id, run.save()));
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        runs.clear();
        for (String id : tag.getAllKeys()) {
            runs.put(id, EncounterRun.load(tag.getCompound(id)));
        }
        started = false;
    }
}
