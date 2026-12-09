package nl.timtoys.corruptedadventure.temple;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.EnumMap;
import java.util.Map;

/**
 * Remembers the natural temple spots of a world in {@code <world>/corruptedadventure/warden_sites.json}. A locator may
 * sample thousands of noise columns (the Veil Cloister's took about a minute), and worldgen asks for every spot again
 * after each start: without this file the first new chunks after a restart wait for it, and with them the server.
 * <p>
 * A plain file like {@code RingSettingsSnapshot}: known before the first chunk, and written from whichever thread
 * found a spot. The spots stay a pure function of the seed and the ring layout; the file only saves the work, and
 * keeps an existing world's temples where they are if a locator changes later.
 */
public final class WardenSiteStore {
    private static final String FILE = CorruptedAdventure.MOD_ID + "/warden_sites.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Map<WardenKind, SiteSpot> STORED = new EnumMap<>(WardenKind.class);
    @Nullable
    private static Path file;
    private static long seed;

    private WardenSiteStore() {
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(WardenSiteStore::onServerAboutToStart);
        gameBus.addListener((ServerStoppedEvent event) -> forget());
    }

    /** The stored spot of {@code kind} in the running world, or null. */
    @Nullable
    static synchronized SiteSpot get(WardenKind kind, long seed) {
        return file != null && WardenSiteStore.seed == seed ? STORED.get(kind) : null;
    }

    /** Stores a spot just found; without a running world (unit tests) nothing happens. */
    static synchronized void put(WardenKind kind, long seed, SiteSpot spot) {
        if (file == null || WardenSiteStore.seed != seed) {
            return;
        }
        STORED.put(kind, spot);
        write(file);
    }

    private static synchronized void onServerAboutToStart(ServerAboutToStartEvent event) {
        forget();
        Path path = event.getServer().getWorldPath(LevelResource.ROOT).resolve(FILE);
        long worldSeed = event.getServer().getWorldData().worldGenOptions().seed();
        if (Files.exists(path)) {
            read(path, worldSeed);
        }
        file = path;
        seed = worldSeed;
    }

    private static synchronized void forget() {
        STORED.clear();
        file = null;
    }

    private static void read(Path path, long worldSeed) {
        try {
            JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (json.get("seed").getAsLong() != worldSeed) {
                CorruptedAdventure.LOGGER.warn("Ignoring {}: it belongs to another seed", path);
                return;
            }
            JsonObject sites = json.getAsJsonObject("sites");
            for (WardenKind kind : WardenKind.values()) {
                JsonElement entry = sites.get(kind.getSerializedName());
                if (entry != null) {
                    JsonObject site = entry.getAsJsonObject();
                    Direction facing = Direction.byName(site.get("facing").getAsString());
                    if (facing != null && facing.getAxis().isHorizontal()) {
                        STORED.put(kind, new SiteSpot(site.get("x").getAsInt(), site.get("z").getAsInt(), facing));
                    }
                }
            }
            CorruptedAdventure.LOGGER.info("Loaded {} warden temple site(s) from {}", STORED.size(), path);
        } catch (IOException | RuntimeException e) {
            // A broken file only costs the search again.
            CorruptedAdventure.LOGGER.warn("Could not read {}; the temple sites are searched again", path, e);
            STORED.clear();
        }
    }

    private static void write(Path path) {
        JsonObject sites = new JsonObject();
        STORED.forEach((kind, spot) -> {
            JsonObject site = new JsonObject();
            site.addProperty("x", spot.x());
            site.addProperty("z", spot.z());
            site.addProperty("facing", spot.facing().getSerializedName());
            sites.add(kind.getSerializedName(), site);
        });
        JsonObject json = new JsonObject();
        json.addProperty("seed", seed);
        json.add("sites", sites);
        // Write-then-move, so a crash can never leave a truncated file behind.
        Path temp = path.resolveSibling(path.getFileName() + ".tmp");
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(temp, GSON.toJson(json));
            Files.move(temp, path, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            CorruptedAdventure.LOGGER.warn("Could not write {}", path, e);
        }
    }
}
