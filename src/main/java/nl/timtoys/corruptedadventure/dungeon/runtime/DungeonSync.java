package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.timtoys.corruptedadventure.dungeon.plan.RegionSpec;
import nl.timtoys.corruptedadventure.network.DungeonRegionsPayload;
import nl.timtoys.corruptedadventure.network.DungeonStatePayload;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * What the client of a player near a dungeon gets (decision 37: fog and sound per region; the client knows no seed):
 * the region table once when they come within {@code syncRange} (also after a login), an empty table when they leave,
 * and the state values the systems set, only what changed, at most twice a second and in payloads of at most ~256
 * bytes. Rendering is the client's ({@code client/dungeon}, D6); without it the client ignores both.
 */
final class DungeonSync {
    private static final int MAX_STATE_BYTES = 256;

    private DungeonSync() {
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                Dungeons dungeons = Dungeons.existing(player.server.overworld());
                if (dungeons != null) {
                    dungeons.all().forEach(dungeon -> dungeon.receivers.remove(player.getUUID()));
                }
            }
        });
    }

    /** Every presence check: who came into range gets the table and every value, who left gets an empty table. */
    static void presence(DungeonInstance dungeon) {
        BoundingBox range = dungeon.bounds().inflatedBy(DungeonInstance.syncRange());
        Set<UUID> now = new HashSet<>();
        for (ServerPlayer player : dungeon.near()) {
            if (range.isInside(player.blockPosition())) {
                now.add(player.getUUID());
                if (dungeon.receivers.add(player.getUUID())) {
                    send(player, regions(dungeon));
                    sendState(player, dungeon, dungeon.values());
                }
            }
        }
        for (UUID gone : List.copyOf(dungeon.receivers)) {
            if (!now.contains(gone)) {
                dungeon.receivers.remove(gone);
                ServerPlayer player = dungeon.level().getServer().getPlayerList().getPlayer(gone);
                if (player != null) {
                    send(player, new DungeonRegionsPayload(dungeon.kind(), List.of()));
                }
            }
        }
    }

    /** The values changed since the last flush, to everyone in range. */
    static void flush(DungeonInstance dungeon) {
        if (dungeon.changedValues.isEmpty()) {
            return;
        }
        Map<String, Float> changed = new LinkedHashMap<>();
        dungeon.changedValues.forEach(key -> changed.put(key, dungeon.value(key)));
        dungeon.changedValues.clear();
        for (UUID uuid : dungeon.receivers) {
            ServerPlayer player = dungeon.level().getServer().getPlayerList().getPlayer(uuid);
            if (player != null) {
                sendState(player, dungeon, changed);
            }
        }
    }

    /** Clears the regions of whoever still has them. */
    static void forget(DungeonInstance dungeon) {
        for (UUID uuid : dungeon.receivers) {
            ServerPlayer player = dungeon.level().getServer().getPlayerList().getPlayer(uuid);
            if (player != null) {
                send(player, new DungeonRegionsPayload(dungeon.kind(), List.of()));
            }
        }
        dungeon.receivers.clear();
    }

    static DungeonRegionsPayload regions(DungeonInstance dungeon) {
        List<DungeonRegionsPayload.Region> regions = new ArrayList<>();
        for (RegionSpec region : dungeon.plan().regions()) {
            regions.add(new DungeonRegionsPayload.Region(region.id(), dungeon.world(region.box()), region.fog(),
                    region.density(), Optional.ofNullable(region.ambient())));
        }
        return new DungeonRegionsPayload(dungeon.kind(), regions);
    }

    /** In parts of at most ~{@link #MAX_STATE_BYTES}. */
    private static void sendState(ServerPlayer player, DungeonInstance dungeon, Map<String, Float> values) {
        Map<String, Float> part = new LinkedHashMap<>();
        int bytes = 0;
        for (Map.Entry<String, Float> entry : values.entrySet()) {
            int size = entry.getKey().getBytes(StandardCharsets.UTF_8).length + 6;
            if (!part.isEmpty() && bytes + size > MAX_STATE_BYTES) {
                send(player, new DungeonStatePayload(dungeon.kind(), part));
                part = new LinkedHashMap<>();
                bytes = 0;
            }
            part.put(entry.getKey(), entry.getValue());
            bytes += size;
        }
        if (!part.isEmpty()) {
            send(player, new DungeonStatePayload(dungeon.kind(), part));
        }
    }

    private static void send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection != null && player.connection.hasChannel(payload.type())) {
            PacketDistributor.sendToPlayer(player, payload);
        }
    }
}
