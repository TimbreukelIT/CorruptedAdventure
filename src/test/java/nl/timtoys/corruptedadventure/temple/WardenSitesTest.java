package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import nl.timtoys.corruptedadventure.config.CommonConfig;
import nl.timtoys.corruptedadventure.config.RingSettings;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.RejectedExecutionException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * What a world remembers of its temples belongs to that world: a thread that outlives its world (a search still running
 * when the server stops) never reaches the next world's file or heights, even when both have the same seed.
 */
class WardenSitesTest {
    private static final long SEED = 20260930L;
    private static final String FILE = "corruptedadventure/warden_sites.json";
    private static final SiteSpot OLD = new SiteSpot(100, -200, Direction.EAST);
    private static final SiteSpot NEW = new SiteSpot(-300, 400, Direction.SOUTH);

    @AfterEach
    void stop() {
        WardenSites.stopped();
    }

    @Test
    void aStoreRemembersItsSpotsForTheNextStart(@TempDir Path world) {
        WardenSiteStore store = WardenSiteStore.open(world, SEED);
        assertNull(store.get(WardenKind.VEIL));
        store.put(WardenKind.VEIL, NEW);
        assertEquals(NEW, WardenSiteStore.open(world, SEED).get(WardenKind.VEIL));
        assertNull(WardenSiteStore.open(world, SEED + 1).get(WardenKind.VEIL), "another seed's file is ignored");
    }

    @Test
    void aSearchOfAClosedWorldWritesNothing(@TempDir Path closed, @TempDir Path next) {
        WardenSiteStore old = WardenSiteStore.open(closed, SEED);
        old.close();
        // The next world has the same seed; the old world's search finds its spot only now.
        WardenSiteStore running = WardenSiteStore.open(next, SEED);
        old.put(WardenKind.VEIL, OLD);

        assertNull(old.get(WardenKind.VEIL));
        assertNull(running.get(WardenKind.VEIL));
        assertFalse(Files.exists(closed.resolve(FILE)), "a closed world's folder is left alone");
        assertFalse(Files.exists(next.resolve(FILE)));
        running.put(WardenKind.VEIL, NEW);
        assertEquals(NEW, WardenSiteStore.open(next, SEED).get(WardenKind.VEIL));
    }

    @Test
    void heightsAreRememberedOnlyOfTheRunningOverworldsTerrain(@TempDir Path world) {
        HolderLookup.Provider vanilla = VanillaRegistries.createLookup();
        NoiseGeneratorSettings settings = vanilla.lookupOrThrow(Registries.NOISE_SETTINGS)
                .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        // Two worlds of the same seed: equal terrain, but not the same world.
        RandomState closed = RandomState.create(settings, vanilla.lookupOrThrow(Registries.NOISE), SEED);
        RandomState running = RandomState.create(settings, vanilla.lookupOrThrow(Registries.NOISE), SEED);
        assertNotSame(closed, running);

        WardenSites.started(SEED, world);
        assertFalse(WardenSites.remembers(running), "nothing is remembered before the overworld loads");
        assertFalse(WardenSites.remembers(null));
        WardenSites.overworldLoaded(running);
        assertTrue(WardenSites.remembers(running));
        assertFalse(WardenSites.remembers(closed));

        Heightmap.Types surface = Heightmap.Types.WORLD_SURFACE_WG;
        // The closed world's thread asks first, with its own (other) terrain: asked every time, never remembered.
        assertEquals(50, WardenSites.sampled(closed, surface, 8, 16, () -> 50));
        assertEquals(51, WardenSites.sampled(closed, surface, 8, 16, () -> 51));
        assertEquals(70, WardenSites.sampled(running, surface, 8, 16, () -> 70));
        assertEquals(70, WardenSites.sampled(running, surface, 8, 16, () -> 99), "asked once per running world");
        assertEquals(64, WardenSites.sampled(running, Heightmap.Types.OCEAN_FLOOR_WG, 8, 16, () -> 64),
                "the floor apart from the surface");

        WardenSites.stopped();
        assertFalse(WardenSites.remembers(running));
        assertEquals(99, WardenSites.sampled(running, surface, 8, 16, () -> 99));
    }

    @Test
    void withoutAThreadASearchFailsAndTheNextOneSearchesAgain(@TempDir Path world) {
        RingLayout layout = new RingLayout(new RingSettings(CommonConfig.DEFAULT_OUTER_RADII, 10200, 96, 128,
                CommonConfig.DEFAULT_TRANSITION_WIDTH_OVERRIDES), RingLayout.noiseSeed(SEED));
        SpotContext context = new SpotContext(WardenKind.VEIL, SEED, layout);
        WardenSites.started(SEED, world);

        CompletableFuture<SiteSpot> failed = WardenSites.prepare(WardenKind.VEIL, context, task -> {
            throw new RejectedExecutionException("no thread");
        });
        CompletionException failure = assertThrows(CompletionException.class, failed::join);
        assertEquals(RejectedExecutionException.class, failure.getCause().getClass());

        SiteSpot found = WardenSites.prepare(WardenKind.VEIL, context, Runnable::run).join();
        assertEquals(WardenKind.VEIL.temple().locate(context), found);
        assertEquals(found, WardenSiteStore.open(world, SEED).get(WardenKind.VEIL), "and the world keeps what was found");
    }
}
