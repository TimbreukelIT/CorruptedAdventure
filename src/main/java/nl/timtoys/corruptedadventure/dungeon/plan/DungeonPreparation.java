package nl.timtoys.corruptedadventure.dungeon.plan;

import com.mojang.logging.LogUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.LevelEvent;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import nl.timtoys.corruptedadventure.worldgen.chunk.RingChunkGenerator;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Makes the temple spots and dungeon plans of the running world before anyone needs them (user, 2026-12-10): when the
 * overworld loads, before its spawn chunks and a new world's first chunk, on threads of their own. A plan costs about a
 * second and the Veil Cloister's search several on a new world; made lazily, each was a stall of worldgen or the server
 * thread. Worldgen, the feature guard and the server thread that ask for one now wait for it instead.
 */
public final class DungeonPreparation {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicInteger THREADS = new AtomicInteger();
    /**
     * Own threads, never the shared worldgen pool: worldgen tasks wait for these, so these must never queue behind
     * them. A search or plan only asks the generator for heights and never waits for a chunk, so nothing here waits
     * for a thread that waits for it. Idle threads end after a minute.
     */
    private static final ExecutorService EXECUTOR = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task, "ca-dungeon-plan-" + THREADS.incrementAndGet());
        thread.setDaemon(true);
        return thread;
    });

    private DungeonPreparation() {
    }

    static void register(IEventBus gameBus) {
        // LOW: after IslandFields and Ring5Fields know the level's fields (a temple's search reads them).
        gameBus.addListener(EventPriority.LOW, DungeonPreparation::onLevelLoad);
    }

    private static void onLevelLoad(LevelEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !Level.OVERWORLD.equals(level.dimension())
                || !(level.getChunkSource().getGenerator() instanceof RingChunkGenerator generator)
                || !Level.OVERWORLD.equals(generator.dimension())) {
            return;
        }
        long seed = level.getSeed();
        if (!WardenSites.isCurrent(seed)) {
            LOGGER.warn("Not preparing the dungeons of seed {}: it is not the running world's", seed);
            return;
        }
        long start = System.nanoTime();
        Map<String, Long> ready = new ConcurrentSkipListMap<>();
        List<CompletableFuture<?>> all = new ArrayList<>();
        for (WardenKind kind : WardenKind.values()) {
            CompletableFuture<SiteSpot> spot = WardenSites.prepare(kind, level, EXECUTOR);
            CompletableFuture<Optional<DungeonPlan>> plan = DungeonPlans.prepare(kind, level, spot, EXECUTOR);
            String name = kind.getSerializedName();
            all.add(spot.whenComplete((found, error) -> {
                if (error == null) {
                    ready.put(name + " spot", since(start));
                }
            }));
            all.add(plan.whenComplete((made, error) -> {
                if (made != null && made.isPresent()) {
                    ready.put(name + " plan", since(start));
                }
            }));
        }
        CompletableFuture.allOf(all.toArray(CompletableFuture[]::new)).whenComplete((done, error) -> {
            if (error != null) {
                LOGGER.warn("Dungeon preparation of seed {} failed after {} ms (ready: {})", seed, since(start), ready, error);
            } else {
                LOGGER.info("Dungeon preparation of seed {} done {} ms after the overworld loaded; ms after it: {}", seed,
                        since(start), ready);
            }
        });
    }

    private static long since(long start) {
        return (System.nanoTime() - start) / 1_000_000L;
    }
}
