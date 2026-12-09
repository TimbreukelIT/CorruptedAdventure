package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornAttack;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornMotion;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornWarden;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.SwordArc;
import nl.timtoys.corruptedadventure.registry.ModAshsworn;

import java.util.function.IntPredicate;

/**
 * The Ashsworn: a summoned one is a statue nothing hurts; woken, a hit from in front counts for more than one from
 * behind while its seal heart is open. The arena changes need a built temple (teststop). In the empty 9 × 7 × 9
 * {@code gametest/hollow_arena}.
 * <p>
 * His motion (M3, batches {@code motion_ash*}): on a stone court high above the test, without an arena (so every
 * survival player is his prey), the sweep hits where the sword passes, the slam's shock runs out from the blade, the
 * grip of phase 2 hands over to the slam, and the wet floor of phase 3 does not let him slide.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AshswornGameTests {
    private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);
    /** The court lies this high above the test position and goes again afterwards. */
    private static final int HEIGHT = 50;
    private static final int COURT = 16;
    private static final int HEADROOM = 13;

    private AshswornGameTests() {
    }

    @GameTest(template = "gametest/hollow_arena", timeoutTicks = 160)
    public static void theSealHeartTakesMoreFromInFrontOnceWoken(GameTestHelper helper) {
        AshswornWarden warden = helper.spawn(ModAshsworn.ASHSWORN.get(), MIDDLE);
        ServerPlayer player = GameTestPlayers.survival(helper);
        float full = warden.getHealth();
        warden.hurt(helper.getLevel().damageSources().playerAttack(player), 20.0F);
        helper.assertTrue(warden.state() == WardenState.SLEEPING && warden.getHealth() == full, "a statue takes nothing");
        warden.awaken();
        helper.runAfterDelay(warden.wakeTicks() + 5, () -> {
            helper.assertTrue(warden.state() == WardenState.ACTIVE, "awake");
            warden.setYRot(0.0F);
            warden.yBodyRot = 0.0F;
            warden.openSeal(100);
            // Yaw 0 looks to +z.
            float front = hit(helper, warden, player, new Vec3(0.0, 0.0, 3.0));
            float back = hit(helper, warden, player, new Vec3(0.0, 0.0, -3.0));
            helper.assertTrue(back > 0.0F && front > back * 1.5F, "front " + front + " against back " + back);
            GameTestPlayers.remove(helper, player);
            warden.discard();
            helper.succeed();
        });
    }

    private static float hit(GameTestHelper helper, AshswornWarden warden, ServerPlayer player, Vec3 offset) {
        player.moveTo(warden.position().add(offset));
        warden.invulnerableTime = 0;
        float before = warden.getHealth();
        warden.hurt(helper.getLevel().damageSources().playerAttack(player), 20.0F);
        return before - warden.getHealth();
    }

    // ------------------------------------------------------------------------------------------------ motion (M3)

    /** The sweep hits where the sword passes, tick by tick: his right first, his left last, nobody under the blade. */
    @GameTest(template = "gametest/empty", batch = "motion_ash", timeoutTicks = 600)
    public static void theSweepHitsWhereTheSwordPasses(GameTestHelper helper) {
        Court court = Court.create(helper);
        AshswornWarden warden = court.wake();
        SwordArc first = AshswornMotion.SWEEP_ARCS.getFirst();
        SwordArc last = AshswornMotion.SWEEP_ARCS.getLast();
        ServerPlayer under = court.player();
        ServerPlayer right = court.player();
        ServerPlayer left = court.player();
        float full = under.getMaxHealth();
        court.fight(warden, () -> {
            court.around(warden, under, 0.0F, 3.0);
            helper.assertTrue(warden.strike(AshswornAttack.SWEEP, under), "the sweep starts");
        }, t -> {
            int blow = AshswornMotion.SWEEP.activeStart();
            if (t == blow - 1) {
                helper.assertTrue(right.getHealth() == full && left.getHealth() == full, "no hit before " + blow);
                // Placed after his step forward, where the sword will pass.
                // Just beyond the tip, where the blade is lowest (he still steps 0.25 closer on the blow).
                court.around(warden, right, first.middleDeg(), first.tipDist() + 0.4);
                court.around(warden, left, last.middleDeg(), last.tipDist() + 0.4);
            } else if (t == blow) {
                helper.assertTrue(right.getHealth() < full, "his right is hit on " + blow);
                helper.assertTrue(left.getHealth() == full, "his left not yet on " + blow);
            } else if (t == AshswornMotion.SWEEP.activeEnd()) {
                helper.assertTrue(left.getHealth() < full, "his left is hit on the last tick");
            } else if (t < 0) {
                helper.assertTrue(under.getHealth() == full, "under the blade nobody is hit");
                court.done(under, right, left);
                return true;
            }
            return false;
        });
    }

    /** The slam's shock: near the blade on the blow, far out on the window's last tick, never one who is off the floor. */
    @GameTest(template = "gametest/empty", batch = "motion_ash_slam", timeoutTicks = 600)
    public static void theSlamsShockRunsOutFromTheBlade(GameTestHelper helper) {
        Court court = Court.create(helper);
        AshswornWarden warden = court.wake();
        ServerPlayer near = court.player();
        ServerPlayer far = court.player();
        ServerPlayer aloft = court.player();
        float full = near.getMaxHealth();
        int count = AshswornMotion.SLAM.activeTicks();
        double reach = AshswornMotion.waveRadius(count - 1, count, AshswornMotion.WAVE_START, 11.0);
        court.fight(warden, () -> {
            Vec3 blade = court.ahead(warden, AshswornMotion.SLAM_FORWARD);
            // Straight ahead, so his aim does not turn: 1.5 short of the blade (0.5 once he has stepped).
            Vec3 before = court.ahead(warden, AshswornMotion.SLAM_FORWARD - 1.5);
            near.teleportTo(before.x, before.y, before.z);
            // Just inside the shock's last ring (he steps one block toward the blade on the way).
            far.teleportTo(blade.x + reach - 0.5, blade.y, blade.z);
            aloft.teleportTo(blade.x - 2.0, blade.y + 1.5, blade.z);
            aloft.setNoGravity(true);
            // Mock players are not moved by a client, which would tell the server whether they stand.
            near.setOnGround(true);
            far.setOnGround(true);
            aloft.setOnGround(false);
            helper.assertTrue(warden.strike(AshswornAttack.SLAM, near), "the slam starts");
        }, t -> {
            int blow = AshswornMotion.SLAM.activeStart();
            if (t == blow - 1) {
                helper.assertTrue(near.getHealth() == full, "no hit before the blow");
                helper.assertFalse(warden.isSealOpen(), "the seal is shut before the blow");
            } else if (t == blow) {
                helper.assertTrue(near.getHealth() < full, "near the blade on the blow");
                helper.assertTrue(far.getHealth() == full, "far out not yet");
                helper.assertTrue(warden.isSealOpen(), "the seal opens on the blow");
            } else if (t == AshswornMotion.SLAM.activeEnd() - 1) {
                helper.assertTrue(far.getHealth() == full, "far out only on the last ring");
            } else if (t == AshswornMotion.SLAM.activeEnd()) {
                helper.assertTrue(far.getHealth() < full, "far out on the last tick");
            } else if (t < 0) {
                helper.assertTrue(aloft.getHealth() == full, "off the floor nobody is hit");
                court.done(near, far, aloft);
                return true;
            }
            return false;
        });
    }

    /** From phase 2 the grip opens a string: the slam takes over on the handover tick, without a pause. */
    @GameTest(template = "gametest/empty", batch = "motion_ash_string", timeoutTicks = 900)
    public static void fromPhaseTwoTheGripHandsOverToTheSlam(GameTestHelper helper) {
        Court court = Court.create(helper);
        AshswornWarden warden = court.wake();
        warden.setNoAi(true);
        ServerPlayer player = court.player();
        player.setInvulnerable(true);
        long[] started = {-1L};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(warden.state() == WardenState.ACTIVE, "awake"))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && warden.mayStrike(), "phase 2"))
                .thenExecute(() -> {
                    court.around(warden, player, 0.0F, 14.0);
                    warden.setTarget(player);
                    helper.assertTrue(warden.strike(AshswornAttack.GRAB_STRING, player), "the string starts");
                    started[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        warden.attackRunner().current() == AshswornMotion.GRAB_TO_SLAM, "the slam out of the grip"))
                .thenExecute(() -> {
                    helper.assertValueEqual(helper.getTick() - started[0], (long) AshswornMotion.GRAB_HANDOVER,
                            "ticks to the slam");
                    helper.assertValueEqual(warden.attackRunner().ticks(), 0, "the slam's first tick");
                })
                .thenWaitUntil(() -> helper.assertFalse(warden.attackRunner().isRunning(), "the string ends"))
                .thenExecute(() -> court.done(player))
                .thenSucceed();
    }

    /** The wet basalt of phase 3 is slick for the fighters, not for a warden. */
    @GameTest(template = "gametest/empty", batch = "motion_ash_floor", timeoutTicks = 100)
    public static void theWetFloorDoesNotLetHimSlide(GameTestHelper helper) {
        AshswornWarden warden = helper.spawn(ModAshsworn.ASHSWORN.get(), new BlockPos(1, 2, 1));
        Pig pig = helper.spawn(net.minecraft.world.entity.EntityType.PIG, new BlockPos(1, 2, 1));
        BlockState wet = ModAshsworn.WET_BASALT.get().defaultBlockState();
        BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.assertValueEqual(wet.getFriction(helper.getLevel(), floor, warden), 0.6F, "his friction");
        helper.assertValueEqual(wet.getFriction(helper.getLevel(), floor, pig), 0.95F, "anyone else's");
        warden.discard();
        pig.discard();
        helper.succeed();
    }

    /** A stone court of its own, high above the test position, with a woken Ashsworn in the middle facing +z. */
    private record Court(GameTestHelper helper, ServerLevel level, BlockPos middle) {
        static Court create(GameTestHelper helper) {
            ServerLevel level = helper.getLevel();
            BlockPos middle = helper.absolutePos(new BlockPos(1, HEIGHT, 1));
            Court court = new Court(helper, level, middle);
            court.force(true);
            court.fill(Blocks.AIR.defaultBlockState(), 0, HEADROOM);
            court.fill(Blocks.SMOOTH_STONE.defaultBlockState(), -1, -1);
            return court;
        }

        private void fill(BlockState state, int fromY, int toY) {
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-COURT, fromY, -COURT), middle.offset(COURT, toY, COURT))) {
                level.setBlock(pos, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }

        private void force(boolean forced) {
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    level.setChunkForced((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z, forced);
                }
            }
        }

        AshswornWarden wake() {
            AshswornWarden warden = ModAshsworn.ASHSWORN.get().create(level);
            warden.moveTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 0.5, 0.0F, 0.0F);
            warden.yBodyRot = 0.0F;
            warden.yHeadRot = 0.0F;
            level.addFreshEntity(warden);
            warden.awaken();
            return warden;
        }

        ServerPlayer player() {
            ServerPlayer player = GameTestPlayers.survival(helper);
            player.teleportTo(middle.getX() + 0.5, middle.getY(), middle.getZ() + 6.5);
            // A mock player is never ticked by a connection, so its spawn protection would never run out.
            for (int i = 0; i <= 60; i++) {
                player.tick();
            }
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            player.setHealth(400.0F);
            return player;
        }

        /** Puts {@code player} {@code distance} out at {@code angle} degrees from his facing (positive: his left). */
        void around(AshswornWarden warden, ServerPlayer player, float angle, double distance) {
            float yaw = (warden.getYRot() - angle) * Mth.DEG_TO_RAD;
            player.teleportTo(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
        }

        /** The point {@code distance} straight ahead of him, at his feet. */
        Vec3 ahead(AshswornWarden warden, double distance) {
            float yaw = warden.getYRot() * Mth.DEG_TO_RAD;
            return new Vec3(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
        }

        /**
         * Once he is awake, {@code start} starts an attack; then {@code each} gets the attack's tick once a tick (-1 when
         * none runs) until it returns true, and the test succeeds. Without AI, so only the attack moves him.
         */
        void fight(AshswornWarden warden, Runnable start, IntPredicate each) {
            warden.setNoAi(true);
            boolean[] state = {false, false};
            helper.onEachTick(() -> {
                if (state[1]) {
                    return;
                }
                if (!state[0]) {
                    if (warden.state() == WardenState.ACTIVE) {
                        start.run();
                        state[0] = true;
                    }
                    return;
                }
                if (each.test(warden.attackRunner().ticks())) {
                    state[1] = true;
                    helper.succeed();
                }
            });
        }

        void done(ServerPlayer... players) {
            level.getEntitiesOfClass(AshswornWarden.class, new net.minecraft.world.phys.AABB(middle).inflate(COURT))
                    .forEach(AshswornWarden::discard);
            for (ServerPlayer player : players) {
                GameTestPlayers.remove(helper, player);
            }
            // The court must not stay as a roof over the tests beside it.
            fill(Blocks.AIR.defaultBlockState(), -1, HEADROOM);
            force(false);
        }
    }
}
