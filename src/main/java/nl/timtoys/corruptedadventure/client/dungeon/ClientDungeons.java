package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.network.ClientboundHandlers;
import nl.timtoys.corruptedadventure.network.DungeonRegionsPayload;
import nl.timtoys.corruptedadventure.network.DungeonStatePayload;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * What the client knows of the seal dungeons nearby (D6): the region table and the state values the runtime sends
 * (D4, {@code DungeonSync}), per warden kind, in world boxes. The client never plans a dungeon itself (it has no seed).
 * An empty table clears a kind (its values with it); everything goes on logging out and with another level. Each tick
 * it finds the region round the camera and drives the fog, the ambience and the mist with it.
 */
public final class ClientDungeons {
    private static final Map<WardenKind, List<ClientRegion>> REGIONS = new EnumMap<>(WardenKind.class);
    private static final Map<WardenKind, Map<String, Float>> VALUES = new EnumMap<>(WardenKind.class);
    /** Every region of every kind, rebuilt when a table changes. */
    private static List<ClientRegion> all = List.of();
    @Nullable
    private static ClientLevel tableLevel;

    private ClientDungeons() {
    }

    public static void register(IEventBus gameBus) {
        ClientboundHandlers.set(DungeonRegionsPayload.TYPE, ClientDungeons::onRegions);
        ClientboundHandlers.set(DungeonStatePayload.TYPE, ClientDungeons::onState);
        gameBus.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> clear());
        gameBus.addListener(ClientTickEvent.Post.class, event -> tick());
        DungeonFog.register(gameBus);
    }

    static void onRegions(DungeonRegionsPayload payload, IPayloadContext context) {
        followLevel();
        if (payload.regions().isEmpty()) {
            REGIONS.remove(payload.kind());
            VALUES.remove(payload.kind());
        } else {
            List<ClientRegion> regions = new ArrayList<>();
            for (DungeonRegionsPayload.Region region : payload.regions()) {
                regions.add(new ClientRegion(payload.kind(), region.id(), region.worldBox(), FogProfiles.of(region.fog()),
                        region.density(), region.ambient().orElse(null)));
            }
            REGIONS.put(payload.kind(), List.copyOf(regions));
        }
        rebuild();
    }

    static void onState(DungeonStatePayload payload, IPayloadContext context) {
        followLevel();
        VALUES.computeIfAbsent(payload.kind(), kind -> new HashMap<>()).putAll(payload.values());
    }

    /** A state value of a kind's dungeon, 0 when it never came. */
    static float value(WardenKind kind, String key) {
        Map<String, Float> values = VALUES.get(kind);
        Float value = values == null ? null : values.get(key);
        return value == null ? 0.0F : value;
    }

    /** How far the lamps thin a region's mist: its value {@code fog.<region id>}. */
    static float thinning(ClientRegion region) {
        return value(region.kind(), "fog." + region.id());
    }

    static List<ClientRegion> regions() {
        return all;
    }

    /** The region the camera is in: of the boxes round it whose profile is an area, the smallest. */
    @Nullable
    static ClientRegion regionAt(Vec3 at) {
        ClientRegion best = null;
        for (ClientRegion region : all) {
            if (region.profile().area() && region.contains(at) && (best == null || region.volume() < best.volume())) {
                best = region;
            }
        }
        return best;
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        followLevel();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            DungeonAmbience.clear();
            return;
        }
        Camera camera = minecraft.gameRenderer.getMainCamera();
        Vec3 at = camera.isInitialized() ? camera.getPosition() : minecraft.player.getEyePosition();
        ClientRegion region = all.isEmpty() ? null : regionAt(at);
        DungeonFog.tick(region, level, at);
        DungeonAmbience.tick(region, at);
        if (!all.isEmpty() && !minecraft.isPaused()) {
            DungeonParticles.tick(region, level, at);
        }
    }

    /** The tables belong to one level: another one (a dimension change, a new world) starts empty. */
    private static void followLevel() {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != tableLevel) {
            REGIONS.clear();
            VALUES.clear();
            all = List.of();
            tableLevel = level;
        }
    }

    private static void rebuild() {
        List<ClientRegion> regions = new ArrayList<>();
        REGIONS.values().forEach(regions::addAll);
        all = List.copyOf(regions);
    }

    private static void clear() {
        REGIONS.clear();
        VALUES.clear();
        all = List.of();
        tableLevel = null;
        DungeonAmbience.clear();
    }
}
