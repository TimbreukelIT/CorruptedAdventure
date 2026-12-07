package nl.timtoys.corruptedadventure.entity.warden.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealProgress;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingWorld;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;

/**
 * The arenas of a level ({@code data/corruptedadventure_wardens.dat}). A ring world's overworld has one per
 * {@link WardenKind} at its natural site, under the kind's name; commands and tests may add or move others.
 */
public final class WardenArenas extends SavedData {
    private static final String FILE_NAME = CorruptedAdventure.MOD_ID + "_wardens";

    private final Map<String, WardenArena> arenas = new LinkedHashMap<>();
    /** Seals to break at the next login (bits as in {@code SealProgress}); only in the overworld's data. */
    private final Map<UUID, Integer> pending = new HashMap<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener(WardenArenas::onLevelTick);
        gameBus.addListener(WardenArenas::onServerStarted);
        gameBus.addListener(EventPriority.LOWEST, WardenArenas::onDeath);
        gameBus.addListener(WardenArenas::onLogout);
        gameBus.addListener(WardenArenas::onLogin);
    }

    private static Factory<WardenArenas> factory() {
        return new Factory<>(WardenArenas::new, WardenArenas::load);
    }

    public static WardenArenas of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(factory(), FILE_NAME);
    }

    @Nullable
    public WardenArena get(String id) {
        return arenas.get(id);
    }

    @Nullable
    public WardenArena get(WardenKind kind) {
        return arenas.get(kind.getSerializedName());
    }

    public Collection<WardenArena> all() {
        return arenas.values();
    }

    /** A new arena (replacing, after a reset, one of the same id). */
    public WardenArena add(ServerLevel level, String id, WardenKind kind, WardenSite site) {
        return add(level, id, kind, kind.definition(), site);
    }

    /** As {@link #add}, with another warden and temple than the kind's own (tests); such an arena is not saved. */
    public WardenArena add(ServerLevel level, String id, WardenKind kind, WardenDefinition definition, WardenSite site) {
        remove(level, id);
        WardenArena arena = new WardenArena(id, kind, definition, site, this::setDirty);
        arenas.put(id, arena);
        setDirty();
        return arena;
    }

    /** Resets and forgets an arena; its statue removes itself. */
    public void remove(ServerLevel level, String id) {
        WardenArena arena = arenas.get(id);
        if (arena != null) {
            arena.reset(level);
            arena.finishRestore(level);
            arenas.remove(id);
            setDirty();
        }
    }

    /** The arena with a seal pedestal at {@code pos}. */
    @Nullable
    public WardenArena withPedestal(BlockPos pos) {
        for (WardenArena arena : arenas.values()) {
            if (arena.pedestalAt(pos) >= 0) {
                return arena;
            }
        }
        return null;
    }

    public boolean protects(BlockPos pos) {
        for (WardenArena arena : arenas.values()) {
            if (arena.protects(pos)) {
                return true;
            }
        }
        return false;
    }

    /** The natural arenas of a ring world's overworld, where missing. */
    public static void ensureNatural(ServerLevel overworld) {
        WardenArenas data = of(overworld);
        for (WardenKind kind : WardenKind.values()) {
            if (data.get(kind) == null) {
                data.add(overworld, kind.getSerializedName(), kind, WardenSites.site(kind, overworld));
            }
        }
    }

    static void credit(ServerPlayer player, WardenKind kind) {
        SealProgress.set(player, kind, true);
        player.giveExperiencePoints(kind.config().experience.get());
        player.sendSystemMessage(Component.translatable("message.corruptedadventure.warden.seal_broken", kind.title()));
    }

    static void creditLater(ServerLevel level, UUID player, WardenKind kind) {
        WardenArenas data = of(level.getServer().overworld());
        data.pending.merge(player, 1 << (kind.seal() - 1), (a, b) -> a | b);
        data.setDirty();
    }

    // ------------------------------------------------------------------------------------------------ events

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        WardenArenas data = level.getDataStorage().get(factory(), FILE_NAME);
        if (data != null) {
            for (WardenArena arena : List.copyOf(data.arenas.values())) {
                arena.tick(level);
            }
        }
    }

    private static void onServerStarted(ServerStartedEvent event) {
        MinecraftServer server = event.getServer();
        if (RingWorld.isActive(server)) {
            ensureNatural(server.overworld());
        }
    }

    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            forEachArena(player.server, (level, arena) -> arena.died(level, player));
        }
    }

    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            forEachArena(player.server, (level, arena) -> arena.leave(level, player));
        }
    }

    /** Every arena of every dimension, with its own level: a fighter may die or leave elsewhere. */
    private static void forEachArena(MinecraftServer server, BiConsumer<ServerLevel, WardenArena> action) {
        for (ServerLevel level : server.getAllLevels()) {
            WardenArenas data = level.getDataStorage().get(factory(), FILE_NAME);
            if (data != null) {
                List.copyOf(data.arenas.values()).forEach(arena -> action.accept(level, arena));
            }
        }
    }

    private static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        WardenArenas data = player.server.overworld().getDataStorage().get(factory(), FILE_NAME);
        Integer seals = data == null ? null : data.pending.remove(player.getUUID());
        if (seals == null) {
            return;
        }
        data.setDirty();
        for (WardenKind kind : WardenKind.values()) {
            if ((seals & 1 << (kind.seal() - 1)) != 0) {
                credit(player, kind);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ NBT

    private static WardenArenas load(CompoundTag tag, HolderLookup.Provider registries) {
        WardenArenas data = new WardenArenas();
        for (Tag element : tag.getList("arenas", Tag.TAG_COMPOUND)) {
            WardenArena arena = WardenArena.load((CompoundTag) element, registries, data::setDirty);
            data.arenas.put(arena.id(), arena);
        }
        for (Tag element : tag.getList("pending", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            data.pending.put(entry.getUUID("player"), entry.getInt("seals"));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        arenas.values().stream().filter(arena -> !arena.hasOwnDefinition()).forEach(arena -> list.add(arena.save()));
        tag.put("arenas", list);
        ListTag owed = new ListTag();
        pending.forEach((uuid, seals) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", uuid);
            entry.putInt("seals", seals);
            owed.add(entry);
        });
        tag.put("pending", owed);
        return tag;
    }
}
