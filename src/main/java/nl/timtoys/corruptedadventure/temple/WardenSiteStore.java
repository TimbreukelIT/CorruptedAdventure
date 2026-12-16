package nl.timtoys.corruptedadventure.temple;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Direction;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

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
 * <p>
 * One per running world, closed when its server stops: a search that outlives its world (daemon threads do) still holds
 * that world's store, so it can never read or write the file of the world opened after it, same seed or not.
 */
public final class WardenSiteStore {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FILE = CorruptedAdventure.MOD_ID + "/warden_sites.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Map<WardenKind, SiteSpot> stored = new EnumMap<>(WardenKind.class);
    private final long seed;
    /** Null once closed. */
    @Nullable
    private Path file;

    private WardenSiteStore(Path file, long seed) {
        this.file = file;
        this.seed = seed;
    }

    /** The store of the world in {@code worldRoot}, knowing what its file holds for this seed. */
    static WardenSiteStore open(Path worldRoot, long seed) {
        WardenSiteStore store = new WardenSiteStore(worldRoot.resolve(FILE), seed);
        if (Files.exists(store.file)) {
            store.read(store.file);
        }
        return store;
    }

    /** The stored spot of {@code kind}, or null (also once closed). */
    @Nullable
    synchronized SiteSpot get(WardenKind kind) {
        return file == null ? null : stored.get(kind);
    }

    /** Stores a spot just found; once closed nothing happens. */
    synchronized void put(WardenKind kind, SiteSpot spot) {
        if (file == null) {
            return;
        }
        stored.put(kind, spot);
        write(file);
    }

    /** The world is gone: from now on nothing is answered or written. */
    synchronized void close() {
        stored.clear();
        file = null;
    }

    private void read(Path path) {
        try {
            JsonObject json = JsonParser.parseString(Files.readString(path)).getAsJsonObject();
            if (json.get("seed").getAsLong() != seed) {
                LOGGER.warn("Ignoring {}: it belongs to another seed", path);
                return;
            }
            JsonObject sites = json.getAsJsonObject("sites");
            for (WardenKind kind : WardenKind.values()) {
                JsonElement entry = sites.get(kind.getSerializedName());
                if (entry != null) {
                    JsonObject site = entry.getAsJsonObject();
                    Direction facing = Direction.byName(site.get("facing").getAsString());
                    if (facing != null && facing.getAxis().isHorizontal()) {
                        stored.put(kind, new SiteSpot(site.get("x").getAsInt(), site.get("z").getAsInt(), facing));
                    }
                }
            }
            LOGGER.info("Loaded {} warden temple site(s) from {}", stored.size(), path);
        } catch (IOException | RuntimeException e) {
            // A broken file only costs the search again.
            LOGGER.warn("Could not read {}; the temple sites are searched again", path, e);
            stored.clear();
        }
    }

    private void write(Path path) {
        JsonObject sites = new JsonObject();
        stored.forEach((kind, spot) -> {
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
            LOGGER.warn("Could not write {}", path, e);
        }
    }
}
