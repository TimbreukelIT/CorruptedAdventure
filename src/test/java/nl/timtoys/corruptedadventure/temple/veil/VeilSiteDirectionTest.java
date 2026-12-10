package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.core.BlockPos;
import nl.timtoys.corruptedadventure.config.CommonConfig;
import nl.timtoys.corruptedadventure.config.RingSettings;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonBlueprint;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.Ring;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.SpotContext;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The teststop of 2026-12-10: De Onderkerk ran from ring 2 to ring 1 (the gully's way in 22 into ring 2, the arena 5,
 * the arch 39). Measured on the plan itself, with the ring function, on the spot the cloister's locator picks.
 */
class VeilSiteDirectionTest {
    private static final RingSettings DEFAULTS = new RingSettings(CommonConfig.DEFAULT_OUTER_RADII, 10200, 96, 128,
            CommonConfig.DEFAULT_TRANSITION_WIDTH_OVERRIDES);
    /** The land of ring 2 round a cloister sunk 14 deep (as the D5 plan tests). */
    private static final TerrainProbe LAND = SamplePlans.flat(14);
    /** Land lower than the court: the shortest bank stair, so the arch stands nearest the Veil Gate. */
    private static final TerrainProbe LOW = SamplePlans.flat(-2);
    private static final long[] SEEDS = {20260930L, 20261210L, 1L, 42L, -7L, 123456789L, 987654321L, 0x5EEDL,
            Long.MAX_VALUE, Long.MIN_VALUE, 31337L, 271828L};

    @Test
    void theWayRunsFromRingOneToRingTwoOnTheLocatedSpot() {
        VeilCloisterDesign design = new VeilCloisterDesign();
        for (long seed : SEEDS) {
            RingLayout layout = new RingLayout(DEFAULTS, RingLayout.noiseSeed(seed));
            SiteSpot spot = design.locate(new SpotContext(WardenKind.VEIL, seed, layout));
            WardenSite site = new WardenSite(new BlockPos(spot.x(), 40, spot.z()), spot.facing());
            for (TerrainProbe terrain : new TerrainProbe[]{LAND, LOW}) {
                assertRunsOutward(layout, plan(design, site, terrain, seed), "seed " + seed);
            }
        }
    }

    /**
     * The finder's own check agrees with the plan: wherever it lets a spot through, the plan's marks run outward. All
     * round the boundary and at the finder's three offsets: {@code locate} on these seeds starts in nearly the same
     * direction (SpotContext's random, see the backlog), so this is what covers the other directions.
     */
    @Test
    void theFindersCheckMatchesThePlan() {
        VeilCloisterDesign design = new VeilCloisterDesign();
        int passed = 0;
        int failed = 0;
        for (long seed : new long[]{20260930L, 42L, 987654321L}) {
            RingLayout layout = new RingLayout(DEFAULTS, RingLayout.noiseSeed(seed));
            SpotContext context = new SpotContext(WardenKind.VEIL, seed, layout);
            for (double offset : new double[]{0.0, -context.halfZone() / 2.0, context.halfZone() / 2.0}) {
                for (int i = 0; i < 64; i++) {
                    int[] at = context.onBoundary(i * Math.PI * 2.0 / 64, offset);
                    if (!VeilSiteFinder.runsOutward(context, at[0], at[1])) {
                        failed++;
                        continue;
                    }
                    passed++;
                    WardenSite site = new WardenSite(new BlockPos(at[0], 40, at[1]),
                            VeilSiteFinder.front(context, at[0], at[1]));
                    assertRunsOutward(layout, plan(design, site, LOW, seed), "seed " + seed + ", offset " + offset
                            + ", angle " + i + "/64");
                }
            }
        }
        // Neither side may be empty, or the check means nothing.
        assertTrue(passed >= 48 && failed >= 48, passed + " passed, " + failed + " failed");
    }

    /** The spot of the teststop (seed 20260930, an old world): the finder now turns it down. */
    @Test
    void theTeststopSpotIsTurnedDown() {
        long seed = 20260930L;
        RingLayout layout = new RingLayout(DEFAULTS, RingLayout.noiseSeed(seed));
        SpotContext context = new SpotContext(WardenKind.VEIL, seed, layout);
        int[] at = context.onBoundary(Math.atan2(-813, 1254), 0.0);
        assertFalse(VeilSiteFinder.runsOutward(context, at[0], at[1]), at[0] + " " + at[1]);
    }

    private static DungeonPlan plan(VeilCloisterDesign design, WardenSite site, TerrainProbe terrain, long seed) {
        return VeilDungeonBlueprint.INSTANCE.embed(new DungeonSite(WardenKind.VEIL, site, design.ports()), terrain, seed);
    }

    /**
     * The arena is measured at its middle, the cloister's origin (as the finder does): {@code node.arena} is only where a
     * teleport lands, 8 towards the front, and where the boundary's noise bends hard the way in can lie level with it.
     */
    private static void assertRunsOutward(RingLayout layout, DungeonPlan plan, String what) {
        BlockPos in = plan.site().world(plan.marks().get("node.geul"));
        BlockPos arena = plan.site().origin();
        BlockPos out = plan.site().world(plan.marks().get("node.uitgang"));
        double dIn = layout.effectiveDistance(in.getX() + 0.5, in.getZ() + 0.5);
        double dArena = layout.effectiveDistance(arena.getX() + 0.5, arena.getZ() + 0.5);
        double dOut = layout.effectiveDistance(out.getX() + 0.5, out.getZ() + 0.5);
        String message = String.format(Locale.ROOT, "%s at %s %s: way in %s %.1f, arena %s %.1f, arch %s %.1f "
                        + "(from 0,0: %.0f / %.0f / %.0f)", what, plan.site().origin().toShortString(), plan.site().facing(),
                in.toShortString(), dIn, arena.toShortString(), dArena, out.toShortString(), dOut,
                Math.hypot(in.getX(), in.getZ()), Math.hypot(arena.getX(), arena.getZ()), Math.hypot(out.getX(), out.getZ()));
        assertTrue(dIn < dArena && dArena < dOut, message);
        assertEquals(Ring.RING_1, layout.sampleOverworld(in.getX() + 0.5, in.getZ() + 0.5).ring(), message);
        assertEquals(Ring.RING_2, layout.sampleOverworld(out.getX() + 0.5, out.getZ() + 0.5).ring(), message);
    }
}
