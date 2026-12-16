package nl.timtoys.corruptedadventure.dungeon.runtime;

import com.mojang.logging.LogUtils;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.dungeon.protect.LightPlacing;
import nl.timtoys.corruptedadventure.dungeon.runtime.anim.MechanismAnimator;
import nl.timtoys.corruptedadventure.dungeon.runtime.mech.CrumbleMechanism;
import nl.timtoys.corruptedadventure.dungeon.runtime.mech.ZoneTrigger;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * One running dungeon: its shared, server-owned state (decision 34). Flags are permanent (levers, shortcuts, the won
 * arena: they survive every reset) or transient (encounters, traps: they fall back when their section is put back).
 * Mechanisms follow the flags ({@link FlagLogic}); after loading everything is applied once more, instantly. When the
 * dungeon has been empty long enough, every section entered since its last reset is put back, never with a player
 * inside. Server thread; ticks only while players are near ({@link DungeonController}).
 */
public final class DungeonInstance {
    private static final Logger LOGGER = LogUtils.getLogger();
    static final int PRESENCE_TICKS = 20;
    /** Blocks round the dungeon within which it wakes up (and its tickets time out when nobody is). */
    static final int NEAR = 32;
    private static final int SYNC_TICKS = 10;
    private static final int TICKET_TIMEOUT_TICKS = 1200;

    private final String id;
    private final DungeonPlan plan;
    private final ServerLevel level;
    @Nullable
    private final String arenaId;
    /** A natural dungeon is saved; one with a plan of its own (tests, dev) is not. */
    private final boolean saved;
    private final Runnable dirty;
    private final List<DungeonSystem> systems;
    private final ContextImpl context;
    private final BoundingBox bounds;
    private final Map<String, SectionSnapshot> sections = new LinkedHashMap<>();
    private final List<BoundingBox> catchVolumes;

    // Saved.
    private final Set<String> permanentFlags = new LinkedHashSet<>();
    /** Transient flag → the section whose reset turns it off ("" = any reset). */
    private final Map<String, String> transientFlags = new LinkedHashMap<>();
    private final Map<String, Float> values = new LinkedHashMap<>();
    /** Permanent mechanisms that opened (never closed again). */
    private final Set<String> opened = new LinkedHashSet<>();
    /** Crumbling floors on their way down: id → ticks left. */
    private final Map<String, Integer> crumbling = new LinkedHashMap<>();
    /** Light sources players placed, removed at the reset. */
    private final Set<BlockPos> lights = new LinkedHashSet<>();
    private long emptySince = -1L;

    // Not saved.
    private final List<ServerPlayer> near = new ArrayList<>();
    private final Map<String, Boolean> applied = new HashMap<>();
    private boolean active;
    private boolean applying;
    private boolean applyAgain;
    /** A mechanism was left alone because its chunks are not in memory: its state is applied once they are. */
    private boolean awaitingChunks;
    private int idleTicks;
    private long ticks;
    @Nullable
    private WardenArena.Status arenaStatus;
    final Set<String> changedValues = new LinkedHashSet<>();
    final Set<UUID> receivers = new HashSet<>();
    final Map<String, LongSet> tickets = new HashMap<>();

    DungeonInstance(ServerLevel level, String id, DungeonPlan plan, @Nullable String arenaId, boolean saved,
                    List<DungeonSystem> systems, Runnable dirty) {
        this.level = level;
        this.id = id;
        this.plan = plan;
        this.arenaId = arenaId;
        this.saved = saved;
        this.dirty = dirty;
        this.systems = List.copyOf(systems);
        this.context = new ContextImpl(this);
        WardenSite site = plan.site();
        this.bounds = site.world(plan.bounds());
        for (SectionSpec section : plan.sections()) {
            sections.put(section.id(), new SectionSnapshot(section, site));
        }
        this.catchVolumes = plan.catchVolumes().stream().map(site::world).toList();
    }

    // ------------------------------------------------------------------------------------------------ queries

    public String id() {
        return id;
    }

    public WardenKind kind() {
        return plan.kind();
    }

    public DungeonPlan plan() {
        return plan;
    }

    public ServerLevel level() {
        return level;
    }

    public WardenSite site() {
        return plan.site();
    }

    /** The plan's bounds in world coordinates. */
    public BoundingBox bounds() {
        return bounds;
    }

    boolean isSaved() {
        return saved;
    }

    public boolean isActive() {
        return active;
    }

    public DungeonContext context() {
        return context;
    }

    public BoundingBox world(BoundingBox local) {
        return plan.site().world(local);
    }

    public boolean flag(String flag) {
        return permanentFlags.contains(flag) || transientFlags.containsKey(flag);
    }

    public boolean isPermanent(String flag) {
        return permanentFlags.contains(flag);
    }

    public float value(String key) {
        return values.getOrDefault(key, 0.0F);
    }

    Map<String, Float> values() {
        return values;
    }

    Set<String> permanentFlags() {
        return permanentFlags;
    }

    Set<String> transientFlags() {
        return transientFlags.keySet();
    }

    Map<String, SectionSnapshot> sections() {
        return sections;
    }

    Set<BlockPos> lights() {
        return lights;
    }

    @Nullable
    public WardenArena arena() {
        return arenaId == null ? null : WardenArenas.of(level).get(arenaId);
    }

    /** Players inside the bounds right now (as of the last presence check). */
    List<ServerPlayer> inside() {
        return near.stream().filter(player -> bounds.isInside(player.blockPosition())).toList();
    }

    List<ServerPlayer> near() {
        return near;
    }

    public List<ServerPlayer> playersIn(String section) {
        SectionSnapshot snapshot = sections.get(section);
        return snapshot == null ? List.of() : List.copyOf(snapshot.players());
    }

    public int peakPlayers(String section) {
        SectionSnapshot snapshot = sections.get(section);
        return snapshot == null ? 0 : snapshot.peak();
    }

    boolean inCatchVolume(BlockPos pos) {
        for (BoundingBox box : catchVolumes) {
            if (box.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    /** Within {@code margin} of the dungeon or of its temple. */
    public boolean isAround(BlockPos pos, int margin) {
        if (bounds.inflatedBy(margin).isInside(pos)) {
            return true;
        }
        WardenArena arena = arena();
        return arena != null && arena.site().world(arena.layout().bounds()).inflatedBy(margin).isInside(pos);
    }

    @Nullable
    public HearthSpec hearth(String hearthId) {
        return plan.hearths().stream().filter(hearth -> hearth.id().equals(hearthId)).findFirst().orElse(null);
    }

    @Nullable
    public MechanismSpec mechanism(String mechanismId) {
        return plan.mechanisms().stream().filter(spec -> spec.id().equals(mechanismId)).findFirst().orElse(null);
    }

    /** The mechanism of {@code type} whose box holds the world position {@code pos}. */
    public Optional<MechanismSpec> mechanismAt(String type, BlockPos pos) {
        return plan.mechanisms().stream().filter(spec -> spec.type().equals(type) && world(spec.box()).isInside(pos))
                .findFirst();
    }

    // ------------------------------------------------------------------------------------------------ state

    /** A permanent flag survives every reset; a transient one falls back when its section is reset. */
    public void setFlag(String flag, boolean on, boolean permanent) {
        boolean was = flag(flag);
        boolean changed;
        if (on && permanent) {
            changed = permanentFlags.add(flag) | transientFlags.remove(flag) != null;
        } else if (on) {
            changed = !was;
            if (changed) {
                transientFlags.put(flag, sectionOf(flag));
            }
        } else {
            changed = permanentFlags.remove(flag) | transientFlags.remove(flag) != null;
        }
        if (changed) {
            dirty.run();
        }
        if (was != flag(flag)) {
            for (DungeonSystem system : systems) {
                system.onFlag(context, flag, !was);
            }
            applyMechanisms(false);
        }
    }

    public void setValue(String key, float value) {
        Float before = values.get(key);
        if (before == null || Math.abs(before - value) > 1.0E-4F) {
            values.put(key, value);
            changedValues.add(key);
            dirty.run();
        }
    }

    /** The section a transient flag belongs to: its mechanism's or encounter's, else "" (any reset). */
    private String sectionOf(String flag) {
        for (MechanismSpec spec : plan.mechanisms()) {
            if (FlagLogic.ownFlag(spec).equals(flag)) {
                return spec.section();
            }
        }
        for (EncounterSpec encounter : plan.encounters()) {
            if (flag.equals(encounter.setsFlag()) || flag.startsWith("encounter." + encounter.id() + ".")
                    || flag.startsWith("miniboss." + encounter.id() + ".")) {
                return encounter.section();
            }
        }
        return "";
    }

    /** Applies what the flags ask of every mechanism and has not been applied yet. Re-entrant through systems. */
    void applyMechanisms(boolean instant) {
        if (applying) {
            applyAgain = true;
            return;
        }
        applying = true;
        try {
            do {
                applyAgain = false;
                awaitingChunks = false;
                for (FlagLogic.Change change : FlagLogic.changes(plan.mechanisms(), this::flag, opened, applied)) {
                    apply(change.spec(), change.open(), instant);
                }
            } while (applyAgain);
        } finally {
            applying = false;
        }
    }

    private void apply(MechanismSpec spec, boolean open, boolean instant) {
        Optional<Mechanism> mechanism = Mechanisms.of(spec.type());
        if (mechanism.isEmpty()) {
            if (applied.put(spec.id(), open) == null) {
                LOGGER.warn("Dungeon {}: mechanism {} has unknown type {}", id, spec.id(), spec.type());
            }
            return;
        }
        BoundingBox box = world(spec.box());
        // In memory, not just ticketed: a block read in a chunk still being generated stalls the server for seconds
        // (a player flying or teleporting here in new terrain). One block round the box, as placing a block asks its
        // neighbours for their shape.
        if (!LoadedChunks.has(level, box, 1)) {
            awaitingChunks = true;
            return;
        }
        if (!instant && !spec.permanent()) {
            capture(spec.section());
        }
        mechanism.get().apply(level, plan, spec, open, instant);
        applied.put(spec.id(), open);
        if (open && spec.permanent() && opened.add(spec.id())) {
            dirty.run();
        }
    }

    /** Saves a section's restore boxes before the runtime changes something transient in it. */
    void capture(String section) {
        SectionSnapshot snapshot = sections.get(section);
        if (snapshot != null) {
            snapshot.capture(level);
        }
    }

    /** Its state changed (a system's own saved state): saved with the next save of the level. */
    void markDirty() {
        dirty.run();
    }

    /** A light source a survival player placed: gone again at the reset. */
    public void recordLight(BlockPos pos) {
        if (lights.add(pos.immutable())) {
            if (emptySince >= 0L) {
                // Placed from outside (the arena): it stays a whole empty period, not until the next presence check.
                emptySince = level.getGameTime();
            }
            dirty.run();
        }
    }

    // ------------------------------------------------------------------------------------------------ reset

    /** Puts a section back: its blocks, its transient flags off, its lights and traps gone, its systems reset. */
    public void resetSection(String section) {
        SectionSnapshot snapshot = sections.get(section);
        if (snapshot == null) {
            return;
        }
        snapshot.reset();
        clearTransient(flagSection -> flagSection.equals(section));
        lights.removeIf(pos -> {
            if (snapshot.touches(pos)) {
                removeLight(pos);
                return true;
            }
            return false;
        });
        crumbling.keySet().removeIf(crumble -> {
            MechanismSpec spec = mechanism(crumble);
            return spec == null || spec.section().equals(section);
        });
        for (DungeonSystem system : systems) {
            system.reset(context, section);
        }
        dirty.run();
        if (snapshot.isRestoring()) {
            // The rest follows the flags now; this section's mechanisms again once its blocks are back.
            applyMechanisms(true);
        } else {
            afterRestore(section);
        }
    }

    /** Every section entered since its reset, plus the flags, lights and traps that belong to none. */
    public void resetAll() {
        for (SectionSnapshot snapshot : List.copyOf(sections.values())) {
            if (snapshot.isEntered() || snapshot.isRestoring() || hasTransientIn(snapshot.id())) {
                resetSection(snapshot.id());
            }
        }
        clearTransient(String::isEmpty);
        lights.forEach(this::removeLight);
        lights.clear();
        crumbling.clear();
        dirty.run();
        applyMechanisms(true);
    }

    private boolean hasTransientIn(String section) {
        return transientFlags.containsValue(section);
    }

    boolean needsReset() {
        for (SectionSnapshot snapshot : sections.values()) {
            if (snapshot.isEntered() || snapshot.isRestoring()) {
                return true;
            }
        }
        for (String flag : transientFlags.keySet()) {
            if (!flag.startsWith("arena.")) {
                return true;
            }
        }
        return !lights.isEmpty() || !crumbling.isEmpty();
    }

    /** Transient flags of matching sections off; the arena flags mirror the arena and stay. */
    private void clearTransient(Predicate<String> section) {
        List<String> off = new ArrayList<>();
        for (Iterator<Map.Entry<String, String>> it = transientFlags.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, String> entry = it.next();
            if (!entry.getKey().startsWith("arena.") && section.test(entry.getValue())) {
                off.add(entry.getKey());
                it.remove();
            }
        }
        for (String flag : off) {
            for (DungeonSystem system : systems) {
                system.onFlag(context, flag, false);
            }
        }
    }

    private void removeLight(BlockPos pos) {
        if (level.getBlockState(pos).is(LightPlacing.LIGHT_SOURCES)) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }
    }

    /** The section's blocks are back: its mechanisms are applied again over them, instantly. */
    private void afterRestore(String section) {
        for (MechanismSpec spec : plan.mechanisms()) {
            if (spec.section().equals(section)) {
                applied.remove(spec.id());
            }
        }
        applyMechanisms(true);
    }

    // ------------------------------------------------------------------------------------------------ tick

    /** Every {@link #PRESENCE_TICKS}: who is near, the empty clock, a reset when it is due. */
    void presence(long now) {
        near.clear();
        BoundingBox around = bounds.inflatedBy(Math.max(NEAR, syncRange()));
        for (ServerPlayer player : level.players()) {
            if (!player.isSpectator() && player.isAlive() && around.isInside(player.blockPosition())) {
                near.add(player);
            }
        }
        boolean someoneInside = !inside().isEmpty();
        if (someoneInside) {
            if (emptySince >= 0L) {
                emptySince = -1L;
                dirty.run();
            }
        } else if (emptySince < 0L) {
            emptySince = now;
            dirty.run();
        }
        if (!near.isEmpty()) {
            idleTicks = 0;
            long resetTicks = ServerConfig.DUNGEONS.emptyResetSeconds.get() * 20L;
            if (!someoneInside && now - emptySince >= resetTicks && needsReset()) {
                resetAll();
                // The empty clock starts again: what changes from outside now (a light in the arena) waits a whole
                // period, and a restore that takes longer than one check is not reset over and over.
                emptySince = now;
            }
        } else {
            idleTicks += PRESENCE_TICKS;
            if (idleTicks >= TICKET_TIMEOUT_TICKS) {
                DungeonTickets.releaseAll(this);
            }
        }
        DungeonSync.presence(this);
        active = !near.isEmpty() || busy();
    }

    private boolean busy() {
        if (!crumbling.isEmpty() || !tickets.isEmpty()) {
            return true;
        }
        for (SectionSnapshot snapshot : sections.values()) {
            if (snapshot.isRestoring()) {
                return true;
            }
        }
        return false;
    }

    static int syncRange() {
        return ServerConfig.DUNGEONS.syncRange.get();
    }

    void tick() {
        ticks++;
        // After loading (and whenever a mechanism's chunks were not there yet) the flags are applied instantly.
        if (ticks % PRESENCE_TICKS == 1 && (awaitingChunks || applied.size() < plan.mechanisms().size())) {
            applyMechanisms(true);
        }
        near.removeIf(player -> player.isRemoved() || player.level() != level);
        tickSections();
        for (ServerPlayer player : List.copyOf(near)) {
            CatchVolumes.check(this, player);
        }
        Hearths.tick(this, near);
        tickTriggers();
        tickCrumbling();
        ArenaLink.update(this);
        int budget = ServerConfig.DUNGEONS.restoreBlocksPerTick.get();
        for (SectionSnapshot snapshot : sections.values()) {
            if (snapshot.isRestoring() && snapshot.step(level, budget)) {
                afterRestore(snapshot.id());
            }
        }
        for (DungeonSystem system : systems) {
            system.tick(context);
        }
        if (ticks % SYNC_TICKS == 0) {
            DungeonSync.flush(this);
        }
    }

    /** Who is in which section; the first one in after a reset saves it, a running restore is finished at once. */
    private void tickSections() {
        for (SectionSnapshot snapshot : sections.values()) {
            snapshot.players().clear();
        }
        for (ServerPlayer player : near) {
            BlockPos feet = player.blockPosition();
            for (SectionSnapshot snapshot : sections.values()) {
                if (snapshot.contains(feet)) {
                    snapshot.players().add(player);
                }
            }
        }
        for (SectionSnapshot snapshot : sections.values()) {
            if (snapshot.players().isEmpty()) {
                continue;
            }
            if (snapshot.isRestoring()) {
                snapshot.step(level, Integer.MAX_VALUE);
                afterRestore(snapshot.id());
                snapshot.players().forEach(this::liftOut);
            }
            boolean first = !snapshot.isEntered();
            snapshot.enter(level);
            if (first) {
                dirty.run();
            }
        }
    }

    /** Whoever stands in a block that was just put back climbs on top of it. */
    private void liftOut(ServerPlayer player) {
        for (int up = 0; up <= 16; up++) {
            if (level.noCollision(player, player.getBoundingBox().move(0.0, up, 0.0))) {
                if (up > 0) {
                    player.teleportTo(player.getX(), player.getY() + up, player.getZ());
                    player.resetFallDistance();
                }
                return;
            }
        }
    }

    /** Zones flag the first player in; a crumbling floor starts to give way under the first one on it. */
    private void tickTriggers() {
        for (MechanismSpec spec : plan.mechanisms()) {
            if (!spec.opensWhen().isEmpty()) {
                continue;
            }
            String own = FlagLogic.ownFlag(spec);
            if (flag(own)) {
                continue;
            }
            switch (spec.type()) {
                case ZoneTrigger.TYPE -> {
                    if (ZoneTrigger.entered(world(spec.box()), near)) {
                        setFlag(own, true, spec.permanent());
                    }
                }
                case CrumbleMechanism.TYPE -> {
                    if (!crumbling.containsKey(spec.id()) && CrumbleMechanism.steppedOn(world(spec.box()), near)) {
                        capture(spec.section());
                        crumbling.put(spec.id(), ServerConfig.DUNGEONS.crumbleDelayTicks.get());
                        CrumbleMechanism.warn(level, world(spec.box()), true);
                        dirty.run();
                    }
                }
                default -> {
                }
            }
        }
    }

    private void tickCrumbling() {
        if (crumbling.isEmpty()) {
            return;
        }
        for (String crumble : List.copyOf(crumbling.keySet())) {
            MechanismSpec spec = mechanism(crumble);
            int left = crumbling.get(crumble) - 1;
            if (spec == null) {
                crumbling.remove(crumble);
            } else if (left <= 0) {
                crumbling.remove(crumble);
                setFlag(FlagLogic.ownFlag(spec), true, spec.permanent());
            } else {
                crumbling.put(crumble, left);
                if (left % 10 == 0) {
                    CrumbleMechanism.warn(level, world(spec.box()), false);
                }
            }
        }
        dirty.run();
    }

    /** A block or trigger in the dungeon spoke. */
    void signal(BlockPos pos, String signal, @Nullable ServerPlayer by) {
        if (Hearths.SIGNAL.equals(signal) && by != null) {
            Hearths.onSignal(this, pos, by);
        }
        for (DungeonSystem system : systems) {
            system.onSignal(context, pos, signal, by);
        }
    }

    void arenaStatus(@Nullable WardenArena.Status status) {
        this.arenaStatus = status;
    }

    @Nullable
    WardenArena.Status arenaStatus() {
        return arenaStatus;
    }

    /** The same dungeon again from this one's saved state, as after a restart; this one is closed. */
    DungeonInstance reload() {
        CompoundTag tag = save();
        close();
        DungeonInstance copy = new DungeonInstance(level, id, plan, arenaId, saved,
                saved ? DungeonSystems.create(plan.kind()) : systems, dirty);
        copy.load(tag, level.registryAccess());
        return copy;
    }

    /**
     * Lets go of everything held (the dungeon is forgotten); its blocks stay as they are. A gate still moving stops there,
     * without its settle: a closing one stays open until a reloaded copy applies its flags.
     */
    void close() {
        MechanismAnimator.stopAll(level, plan.site());
        DungeonTickets.releaseAll(this);
        DungeonSync.forget(this);
        // dungeons (D7): the systems' own close (boss bars).
        for (DungeonSystem system : systems) {
            system.close();
        }
    }

    // ------------------------------------------------------------------------------------------------ NBT

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("version", plan.version());
        tag.put("permanent", strings(permanentFlags));
        CompoundTag flags = new CompoundTag();
        transientFlags.forEach(flags::putString);
        tag.put("transient", flags);
        CompoundTag savedValues = new CompoundTag();
        values.forEach(savedValues::putFloat);
        tag.put("values", savedValues);
        tag.put("opened", strings(opened));
        CompoundTag crumbles = new CompoundTag();
        crumbling.forEach(crumbles::putInt);
        tag.put("crumbling", crumbles);
        tag.putLongArray("lights", lights.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLong("emptySince", emptySince);
        CompoundTag savedSections = new CompoundTag();
        sections.forEach((section, snapshot) -> savedSections.put(section, snapshot.save()));
        tag.put("sections", savedSections);
        CompoundTag savedSystems = new CompoundTag();
        for (DungeonSystem system : systems) {
            savedSystems.put(system.id(), system.save());
        }
        tag.put("systems", savedSystems);
        return tag;
    }

    /** Takes over saved state; state of another blueprint version is dropped (the dungeon starts fresh). */
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        if (tag.getInt("version") != plan.version()) {
            LOGGER.info("Dungeon {}: saved state of blueprint version {} dropped (now {})", id, tag.getInt("version"),
                    plan.version());
            return;
        }
        tag.getList("permanent", Tag.TAG_STRING).forEach(flag -> permanentFlags.add(flag.getAsString()));
        CompoundTag flags = tag.getCompound("transient");
        flags.getAllKeys().forEach(flag -> transientFlags.put(flag, flags.getString(flag)));
        CompoundTag savedValues = tag.getCompound("values");
        savedValues.getAllKeys().forEach(key -> values.put(key, savedValues.getFloat(key)));
        tag.getList("opened", Tag.TAG_STRING).forEach(mechanism -> opened.add(mechanism.getAsString()));
        CompoundTag crumbles = tag.getCompound("crumbling");
        crumbles.getAllKeys().forEach(crumble -> crumbling.put(crumble, crumbles.getInt(crumble)));
        for (long pos : tag.getLongArray("lights")) {
            lights.add(BlockPos.of(pos));
        }
        emptySince = tag.contains("emptySince") ? tag.getLong("emptySince") : -1L;
        CompoundTag savedSections = tag.getCompound("sections");
        sections.forEach((section, snapshot) -> {
            if (savedSections.contains(section)) {
                snapshot.load(savedSections.getCompound(section), registries);
            }
        });
        CompoundTag savedSystems = tag.getCompound("systems");
        for (DungeonSystem system : systems) {
            if (savedSystems.contains(system.id())) {
                system.load(savedSystems.getCompound(system.id()));
            }
        }
    }

    private static ListTag strings(Set<String> set) {
        ListTag list = new ListTag();
        set.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }
}
