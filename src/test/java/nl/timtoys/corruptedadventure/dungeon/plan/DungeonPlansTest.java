package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.Direction;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The waiting of the preplan: whoever asks for a plan being made waits for it, so every way a plan can fail to be made
 * must end that wait and leave the count of plans in the making as it was.
 */
class DungeonPlansTest {
    private static final WardenKind KIND = WardenKind.VEIL;
    private static final SiteSpot SPOT = new SiteSpot(40, -60, Direction.NORTH);
    private static final Executor SAME_THREAD = Runnable::run;
    private static final Executor NO_THREAD = task -> {
        throw new RejectedExecutionException("no thread");
    };

    @Test
    void aPlanIsMadeOnceItsSpotIsFound() {
        int pending = DungeonPlans.pending();
        DungeonPlans.Known known = claimed(101L);
        DungeonPlan plan = SamplePlans.sample();
        CompletableFuture<SiteSpot> spot = new CompletableFuture<>();
        DungeonPlans.start(KIND, known, spot, SAME_THREAD, at -> {
            assertSame(SPOT, at);
            return plan;
        });
        assertFalse(known.plan.isDone());
        assertEquals(pending + 1, DungeonPlans.pending());

        spot.complete(SPOT);
        assertSame(plan, known.plan.join().orElseThrow());
        assertEquals(pending, DungeonPlans.pending());
        assertFalse(DungeonPlans.claim(KIND, 101L).mine(), "the plan made is the one everyone gets");
    }

    @Test
    void withoutAThreadThePlanFailsInsteadOfWaitingForEver() {
        for (boolean foundFirst : new boolean[]{false, true}) {
            long seed = foundFirst ? 102L : 112L;
            int pending = DungeonPlans.pending();
            DungeonPlans.Known known = claimed(seed);
            CompletableFuture<SiteSpot> spot = new CompletableFuture<>();
            if (foundFirst) {
                spot.complete(SPOT);
            }
            DungeonPlans.start(KIND, known, spot, NO_THREAD, at -> {
                throw new AssertionError("nothing can run");
            });
            spot.complete(SPOT);

            assertTrue(known.plan.isCompletedExceptionally(), "found first: " + foundFirst);
            CompletionException failure = assertThrows(CompletionException.class, known.plan::join);
            assertEquals(RejectedExecutionException.class, failure.getCause().getClass());
            assertEquals(pending, DungeonPlans.pending(), "found first: " + foundFirst);
            // The next one to ask makes it, as without this attempt.
            DungeonPlans.Claim next = DungeonPlans.claim(KIND, seed);
            assertTrue(next.mine());
            DungeonPlans.make(KIND, next.known(), Optional::empty);
            assertEquals(pending, DungeonPlans.pending());
        }
    }

    @Test
    void aFailedSearchFailsThePlanAndIsCountedOnce() {
        int pending = DungeonPlans.pending();
        DungeonPlans.Known known = claimed(103L);
        CompletableFuture<SiteSpot> spot = new CompletableFuture<>();
        DungeonPlans.start(KIND, known, spot, SAME_THREAD, at -> {
            throw new AssertionError("there is no spot");
        });
        spot.completeExceptionally(new IllegalStateException("no spot"));

        CompletionException failure = assertThrows(CompletionException.class, known.plan::join);
        assertEquals("no spot", failure.getCause().getMessage());
        assertEquals(pending, DungeonPlans.pending());
        assertTrue(DungeonPlans.claim(KIND, 103L).mine());
        DungeonPlans.make(KIND, DungeonPlans.claim(KIND, 103L).known(), Optional::empty);
        assertEquals(pending, DungeonPlans.pending());
    }

    @Test
    void everyFeatureWaitsWhileAPlanIsBeingMade() throws Exception {
        DungeonPlans.Known known = claimed(104L);
        // Another world's features do not wait for it.
        DungeonPlans.awaitPlans(105L);
        CompletableFuture<Void> feature = CompletableFuture.runAsync(() -> DungeonPlans.awaitPlans(104L));
        assertThrows(TimeoutException.class, () -> feature.get(300, TimeUnit.MILLISECONDS));

        DungeonPlans.make(KIND, known, Optional::empty);
        feature.get(10, TimeUnit.SECONDS);
        DungeonPlans.awaitPlans(104L);
    }

    /** A plan of this seed that the test must make. */
    private static DungeonPlans.Known claimed(long seed) {
        DungeonPlans.Claim claim = DungeonPlans.claim(KIND, seed);
        assertTrue(claim.mine());
        return claim.known();
    }
}
