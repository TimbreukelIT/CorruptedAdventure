package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.lostkeeper.KeeperArrival;
import nl.timtoys.corruptedadventure.entity.lostkeeper.KeeperMistTraces;
import nl.timtoys.corruptedadventure.entity.lostkeeper.TheLostKeeper;
import nl.timtoys.corruptedadventure.entity.nightmare.DefaultNightmareArrival;
import nl.timtoys.corruptedadventure.entity.nightmare.NightmareKind;
import nl.timtoys.corruptedadventure.entity.nightmare.director.NightmareDirector;
import nl.timtoys.corruptedadventure.entity.nightmare.director.NightmareDirectorData;
import nl.timtoys.corruptedadventure.entity.nightmare.director.NightmareRings;
import nl.timtoys.corruptedadventure.entity.nightmare.director.NightmareState;
import nl.timtoys.corruptedadventure.ring.Ring;

import java.util.function.BiConsumer;

/**
 * The Lost Keeper's own arrival through the director ({@link KeeperArrival}, as {@code /ca nightmare arrive}): next to
 * big water it rises out of it, without water it appears in the air ahead of its target and swims to them; and the
 * wisps it leaves while it roams stay bounded. The director is a test one whose ring 4 is the test's bounds. The arrival
 * runs without AI afterwards (no fight against the mock player).
 *
 * <p>The arrival looks through the heightmap for big water round its target (32 blocks by default, 24 up and down), and
 * a whole run shares one grid that is never cleared: a temple another test builds high over the arena hides a pool in
 * it, and a neighbour's pool can lie nearer to the distance the keeper likes than the test's own. So these tests have a
 * sky of their own, straight above {@code gametest/hollow_arena} and a little under the build limit: nothing is built
 * over it, and whatever lies below is further than the search looks down. Each test takes its pool, its player and its
 * keeper away again, also when it fails.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KeeperArrivalGameTests {
    private static final String ARENA = "gametest/hollow_arena";
    /** The pool's floor lies this far under the build limit: room over it for the keeper in the air. */
    private static final int SKY_UNDER_LIMIT = 40;
    /** The pool: water this deep inside stone walls round x and z 1–7. */
    private static final int POOL_DEPTH = 5;
    /** Ticks after the omens within which it must have come. */
    private static final int APPEAR_TICKS = 60;

    private KeeperArrivalGameTests() {
    }

    @GameTest(template = ARENA, batch = "lost_keeper_arrival_water", timeoutTicks = 100)
    public static void nextToBigWaterItRisesOutOfIt(GameTestHelper helper) {
        int top = sky(helper) + POOL_DEPTH;
        try {
            pool(helper);
            // On the wall's corner, beside the pool.
            arrival(helper, new Vec3(0.5, top + 1.0, 0.5), (player, keeper) -> {
                double surface = helper.absolutePos(new BlockPos(0, top, 0)).getY() + 1.0;
                AABB water = new AABB(Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(1, top - POOL_DEPTH + 1, 1))),
                        Vec3.atLowerCornerOf(helper.absolutePos(new BlockPos(8, top + 1, 8))));
                // Not ticked yet, so isInWater() is not set: its head is in the water.
                helper.assertTrue(helper.getLevel().getFluidState(BlockPos.containing(keeper.headCentre())).is(FluidTags.WATER),
                        "it starts in the water: " + keeper.headCentre());
                helper.assertTrue(keeper.headCentre().y < surface - 1.0, "under the surface: " + keeper.headCentre().y);
                helper.assertTrue(water.contains(keeper.position()), "in the pool: " + keeper.position());
                helper.assertTrue(keeper.isArriving() && keeper.isDirected(), "arriving, for the director");
                helper.assertTrue(keeper.getTarget() == player, "after its target");
            });
        } finally {
            drain(helper);
        }
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "lost_keeper_arrival_air", timeoutTicks = 100)
    public static void withoutWaterItAppearsInTheAirAheadAndSwimsToItsTarget(GameTestHelper helper) {
        // In the tests' sky: no water within reach of the search, free air all round.
        arrival(helper, new Vec3(4.5, sky(helper), 4.5), (player, keeper) -> {
            double distance = keeper.position().distanceTo(player.position());
            double air = ServerConfig.LOST_KEEPER.arrivalAirDistance.get();
            helper.assertFalse(helper.getLevel().getFluidState(BlockPos.containing(keeper.headCentre())).is(FluidTags.WATER),
                    "not in water");
            helper.assertTrue(distance > air * 0.5 && distance < air + 10.0, "some way ahead in the air: " + distance);
            helper.assertTrue(keeper.getY() > player.getY(), "above its target");
            helper.assertTrue(keeper.isArriving() && keeper.isDirected(), "arriving, for the director");
        });
        helper.succeed();
    }

    @GameTest(template = ARENA, batch = "lost_keeper_arrival_water")
    public static void itsWispsLieOnTheWaterAndStayBounded(GameTestHelper helper) {
        int top = sky(helper) + POOL_DEPTH;
        try {
            pool(helper);
            KeeperMistTraces.clear();
            ServerLevel level = helper.getLevel();
            BlockPos over = helper.absolutePos(new BlockPos(4, top + 1, 4));
            int max = ServerConfig.LOST_KEEPER.maxTraces.get();
            for (int k = 0; k < max + 2; k++) {
                helper.assertTrue(KeeperMistTraces.leave(level, over), "a wisp on the water");
            }
            helper.assertValueEqual(KeeperMistTraces.count(), max, "wisps at most");
            // Nothing in the world changed: the water is still water, nothing on it.
            helper.assertBlockPresent(Blocks.WATER, new BlockPos(4, top, 4));
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, top + 1, 4));
        } finally {
            KeeperMistTraces.clear();
            drain(helper);
        }
        helper.succeed();
    }

    /**
     * A player at {@code at} (relative) for whom it comes, and {@code checks} on the two of them; both are gone again
     * afterwards, whatever the checks say.
     */
    private static void arrival(GameTestHelper helper, Vec3 at, BiConsumer<ServerPlayer, TheLostKeeper> checks) {
        ServerPlayer player = playerAt(helper, at);
        try {
            TheLostKeeper keeper = arrive(helper, player);
            try {
                checks.accept(player, keeper);
            } finally {
                keeper.discard();
            }
        } finally {
            GameTestPlayers.remove(helper, player);
        }
    }

    /** Starts its omens through the director and ticks it until it is here; fails if it never comes. */
    private static TheLostKeeper arrive(GameTestHelper helper, ServerPlayer player) {
        ServerLevel level = helper.getLevel();
        NightmareDirectorData data = new NightmareDirectorData();
        KeeperArrival arrival = new KeeperArrival();
        NightmareDirector director = NightmareDirector.forTest(rings(helper), data,
                kind -> kind == NightmareKind.LOST_KEEPER ? arrival : DefaultNightmareArrival.INSTANCE);
        helper.assertTrue(director.arrive(level, NightmareKind.LOST_KEEPER, player) == NightmareDirector.ArriveResult.COMING,
                "the omens start");
        NightmareState state = data.get(NightmareKind.LOST_KEEPER);
        int ticks = arrival.omenTicks() + APPEAR_TICKS;
        for (long now = 0; now < ticks; now++) {
            director.tick(level, now);
            if (state.phase() == NightmareState.Phase.PRESENT) {
                if (level.getEntity(state.entity()) instanceof TheLostKeeper keeper) {
                    // Without AI from here: no fight against the mock player.
                    keeper.setNoAi(true);
                    if (now < arrival.omenTicks()) {
                        keeper.discard();
                        helper.fail("before the omens are over: " + now);
                    }
                    return keeper;
                }
                helper.fail("present without its entity");
            }
            helper.assertTrue(state.phase() == NightmareState.Phase.COMING, "coming: " + state.phase());
        }
        helper.fail("it never came: " + state.phase());
        throw new IllegalStateException();
    }

    /** The floor of the tests' sky (relative): where the pool stands, and where the player of the air test hangs. */
    private static int sky(GameTestHelper helper) {
        return helper.getLevel().getMaxBuildHeight() - SKY_UNDER_LIMIT - helper.absolutePos(BlockPos.ZERO).getY();
    }

    /** Stone floor and walls in the sky with water inside (7 × 7, {@link #POOL_DEPTH} deep), open to the heightmap. */
    private static void pool(GameTestHelper helper) {
        int floor = sky(helper);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                helper.setBlock(x, floor, z, Blocks.STONE);
                boolean wall = x == 0 || x == 8 || z == 0 || z == 8;
                for (int y = 1; y <= POOL_DEPTH; y++) {
                    helper.setBlock(x, floor + y, z, wall ? Blocks.STONE : Blocks.WATER);
                }
            }
        }
        ServerLevel level = helper.getLevel();
        for (int x = 1; x < 8; x++) {
            for (int z = 1; z < 8; z++) {
                BlockPos top = helper.absolutePos(new BlockPos(x, floor + POOL_DEPTH, z));
                int highest = level.getHeight(Heightmap.Types.MOTION_BLOCKING, top.getX(), top.getZ()) - 1;
                helper.assertTrue(highest == top.getY(), "something lies over the pool: " + top.atY(highest));
            }
        }
    }

    /** Takes the pool away again: no water is left in the sky for a test that comes later. */
    private static void drain(GameTestHelper helper) {
        int floor = sky(helper);
        for (int x = 0; x < 9; x++) {
            for (int z = 0; z < 9; z++) {
                for (int y = POOL_DEPTH; y >= 0; y--) {
                    helper.setBlock(x, floor + y, z, Blocks.AIR);
                }
            }
        }
    }

    private static ServerPlayer playerAt(GameTestHelper helper, Vec3 relative) {
        ServerPlayer player = GameTestPlayers.survival(helper);
        Vec3 at = helper.absoluteVec(relative);
        player.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        return player;
    }

    /** Ring 4 is exactly the test's bounds (and the air above them); outside lies the void. */
    private static NightmareRings rings(GameTestHelper helper) {
        AABB bounds = helper.getBounds();
        return new NightmareRings() {
            @Override
            public Ring ringAt(double x, double z) {
                return x >= bounds.minX && x <= bounds.maxX && z >= bounds.minZ && z <= bounds.maxZ ? Ring.RING_4 : Ring.VOID;
            }

            @Override
            public double innerRadius(Ring ring) {
                return 0.0;
            }

            @Override
            public double outerRadius(Ring ring) {
                return 1.0;
            }
        };
    }
}
