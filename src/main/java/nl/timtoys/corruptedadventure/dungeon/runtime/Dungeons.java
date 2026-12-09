package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPresence;
import nl.timtoys.corruptedadventure.dungeon.protect.DungeonProtection;
import nl.timtoys.corruptedadventure.dungeon.protect.DungeonTeleportGuard;
import nl.timtoys.corruptedadventure.dungeon.runtime.mech.BuiltInMechanisms;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The running dungeons of the overworld ({@code data/corruptedadventure_dungeons.dat}). A natural dungeon (id = its
 * warden kind's name) runs only when its boundary has a plan and this world's temple was generated with it
 * ({@link DungeonPresence}); otherwise the runtime stays off for it. It is looked up lazily, once a player comes within
 * {@link #RESOLVE_RANGE} of its temple. Tests and dev tools add dungeons with a plan of their own (not saved).
 */
public final class Dungeons extends SavedData {
    private static final String FILE_NAME = CorruptedAdventure.MOD_ID + "_dungeons";
    /** Horizontal blocks round a temple within which its dungeon is looked up. */
    static final int RESOLVE_RANGE = 224;
    private static final long RETRY_TICKS = 600L;
    @Nullable
    private static Dungeons current;

    private final ServerLevel level;
    private final Map<String, DungeonInstance> instances = new LinkedHashMap<>();
    /** Saved state of natural dungeons not looked up yet this session. */
    private final Map<String, CompoundTag> stored = new HashMap<>();
    /** Natural dungeons known to be generated: no structure lookup needed again. */
    private final Set<String> generated = new LinkedHashSet<>();
    private final Map<WardenKind, Long> retryAt = new EnumMap<>(WardenKind.class);

    private Dungeons(ServerLevel level) {
        this.level = level;
    }

    public static void register(IEventBus modBus, IEventBus gameBus) {
        DungeonTickets.register(modBus);
        BuiltInMechanisms.register(gameBus);
        gameBus.addListener(DungeonController::onLevelTick);
        gameBus.addListener(Dungeons::onServerStarted);
        gameBus.addListener(Dungeons::onServerStopped);
        Hearths.register(gameBus);
        DungeonSync.register(gameBus);
        DungeonTeleportGuard.register(gameBus);
    }

    /** The overworld's dungeons. */
    public static Dungeons of(ServerLevel overworld) {
        Dungeons data = current;
        if (data != null && data.level == overworld) {
            return data;
        }
        data = overworld.getDataStorage().computeIfAbsent(
                new Factory<>(() -> new Dungeons(overworld), (tag, registries) -> load(overworld, tag, registries)),
                FILE_NAME);
        current = data;
        return data;
    }

    /** The dungeons of {@code level} if it is the overworld, else null (dungeons live in the overworld only). */
    @Nullable
    public static Dungeons existing(Level level) {
        return level instanceof ServerLevel serverLevel && serverLevel.dimension() == Level.OVERWORLD ? of(serverLevel) : null;
    }

    /** The natural dungeon of {@code kind}: only with a plan and a temple generated with it, else null. */
    @Nullable
    public DungeonInstance get(WardenKind kind) {
        DungeonInstance dungeon = instances.get(kind.getSerializedName());
        return dungeon != null ? dungeon : resolve(kind);
    }

    /** A dungeon by id; a kind's name finds (and looks up) its natural dungeon. */
    @Nullable
    public DungeonInstance find(String id) {
        DungeonInstance dungeon = instances.get(id);
        if (dungeon != null) {
            return dungeon;
        }
        for (WardenKind kind : WardenKind.values()) {
            if (kind.getSerializedName().equals(id)) {
                return resolve(kind);
            }
        }
        return null;
    }

    /** The dungeon whose bounds hold {@code pos}, or null. */
    @Nullable
    public DungeonInstance at(BlockPos pos) {
        for (DungeonInstance dungeon : instances.values()) {
            if (dungeon.bounds().isInside(pos)) {
                return dungeon;
            }
        }
        return null;
    }

    public Collection<DungeonInstance> all() {
        return instances.values();
    }

    /**
     * A dungeon with a plan of its own (tests, dev), replacing one with the same id; not saved. {@code arenaId} names
     * the arena it reads ({@code WardenArenas}), or null for none; {@code systems} replace the registered ones.
     */
    public DungeonInstance add(String id, DungeonPlan plan, @Nullable String arenaId, List<DungeonSystem> systems) {
        remove(id);
        DungeonInstance dungeon = new DungeonInstance(level, id, plan, arenaId, false, systems, this::setDirty);
        instances.put(id, dungeon);
        reindex();
        return dungeon;
    }

    /** Forgets a dungeon (its blocks stay as they are). */
    public void remove(String id) {
        DungeonInstance dungeon = instances.remove(id);
        if (dungeon != null) {
            dungeon.close();
            stored.remove(id);
            setDirty();
            reindex();
        }
    }

    /**
     * Saves a dungeon and loads it again, as a restart would (tests, dev): the new instance applies every mechanism once
     * more. Null for an unknown id.
     */
    @Nullable
    public DungeonInstance reload(String id) {
        DungeonInstance dungeon = instances.get(id);
        if (dungeon == null) {
            return null;
        }
        DungeonInstance copy = dungeon.reload();
        instances.put(id, copy);
        reindex();
        return copy;
    }

    @Nullable
    private DungeonInstance resolve(WardenKind kind) {
        String id = kind.getSerializedName();
        Optional<DungeonPlan> plan = DungeonPlans.plan(kind, level);
        if (plan.isEmpty() || !generated.contains(id) && !DungeonPresence.isGenerated(level, kind)) {
            return null;
        }
        if (generated.add(id)) {
            setDirty();
        }
        DungeonInstance dungeon = new DungeonInstance(level, id, plan.get(), id, true, DungeonSystems.create(kind),
                this::setDirty);
        CompoundTag saved = stored.remove(id);
        if (saved != null) {
            dungeon.load(saved, level.registryAccess());
        }
        instances.put(id, dungeon);
        reindex();
        return dungeon;
    }

    /** Every presence check: natural dungeons of temples with a player near are looked up (a failure waits a while). */
    void resolveNear(long now) {
        if (level.players().isEmpty()) {
            return;
        }
        WardenArenas arenas = WardenArenas.of(level);
        for (WardenKind kind : WardenKind.values()) {
            if (instances.containsKey(kind.getSerializedName()) || retryAt.getOrDefault(kind, 0L) > now) {
                continue;
            }
            WardenArena arena = arenas.get(kind);
            if (arena == null) {
                retryAt.put(kind, now + RETRY_TICKS);
                continue;
            }
            BlockPos origin = arena.site().origin();
            for (ServerPlayer player : level.players()) {
                if (Math.abs(player.getX() - origin.getX()) <= RESOLVE_RANGE && Math.abs(player.getZ() - origin.getZ()) <= RESOLVE_RANGE) {
                    if (resolve(kind) == null) {
                        retryAt.put(kind, now + RETRY_TICKS);
                    }
                    break;
                }
            }
        }
    }

    private void reindex() {
        Map<String, List<BoundingBox>> boxes = new LinkedHashMap<>();
        for (DungeonInstance dungeon : instances.values()) {
            boxes.put(dungeon.id(), dungeon.plan().protect().stream().map(dungeon::world).toList());
        }
        DungeonProtection.update(level, boxes);
    }

    private static void onServerStarted(ServerStartedEvent event) {
        // Dungeons known to be generated are protected from the first tick on.
        Dungeons data = of(event.getServer().overworld());
        for (String id : List.copyOf(data.generated)) {
            data.find(id);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        current = null;
        DungeonProtection.clear();
    }

    // ------------------------------------------------------------------------------------------------ NBT

    private static Dungeons load(ServerLevel level, CompoundTag tag, HolderLookup.Provider registries) {
        Dungeons data = new Dungeons(level);
        CompoundTag saved = tag.getCompound("dungeons");
        saved.getAllKeys().forEach(id -> data.stored.put(id, saved.getCompound(id)));
        tag.getList("generated", Tag.TAG_STRING).forEach(id -> data.generated.add(id.getAsString()));
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag saved = new CompoundTag();
        stored.forEach(saved::put);
        for (DungeonInstance dungeon : instances.values()) {
            if (dungeon.isSaved()) {
                saved.put(dungeon.id(), dungeon.save());
            }
        }
        tag.put("dungeons", saved);
        ListTag known = new ListTag();
        generated.forEach(id -> known.add(StringTag.valueOf(id)));
        tag.put("generated", known);
        return tag;
    }

    /** For the presence check: a copy, so a dungeon may be removed while the others are looked at. */
    List<DungeonInstance> snapshot() {
        return new ArrayList<>(instances.values());
    }
}
