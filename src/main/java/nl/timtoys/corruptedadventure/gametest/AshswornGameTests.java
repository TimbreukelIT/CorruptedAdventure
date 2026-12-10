package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornAttack;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornMotion;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornWarden;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.SwordArc;
import nl.timtoys.corruptedadventure.registry.ModAshsworn;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.ashsworn.AshswornTemple;

import java.util.List;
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
    /** The arena stage of the regression tests (M2 review lessons): floor and pedestals of the real temple's arena. */
    private static final int STAGE_HALF = 30;
    private static final TempleDesign STAGE = new Stage();
    private static final WardenDefinition DEFINITION =
            new WardenDefinition(() -> ModAshsworn.ASHSWORN.get(), () -> STAGE);
    /** Less than any blow of his (the sweep is his attack damage, 18), more than the ash or embers that tick on a fighter. */
    private static final float BLOW_FLOOR = 4.0F;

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
                // Where the sword will pass: the blow lands before the last quarter of his step (land, then step).
                // Just beyond the tip, where the blade is lowest.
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
        double reach = AshswornMotion.waveRadius(count - 1, count, AshswornMotion.WAVE_START,
                ServerConfig.ASHSWORN.slamRadius.get());
        court.fight(warden, () -> {
            Vec3 blade = court.ahead(warden, AshswornMotion.SLAM_FORWARD);
            // Straight ahead, so his aim does not turn: 1.5 short of the blade, 0.75 on the blow (3 of his 4 steps).
            Vec3 before = court.ahead(warden, AshswornMotion.SLAM_FORWARD - 1.5);
            near.teleportTo(before.x, before.y, before.z);
            // Just inside the shock's last ring, square to his facing (his step moves the blade along it, not toward this).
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

    /** The friction of the wet basalt of phase 3: slick for the fighters, as plain stone for a warden. */
    @GameTest(template = "gametest/empty", batch = "motion_ash_floor", timeoutTicks = 100)
    public static void theWetFloorIsSlickOnlyForTheFighters(GameTestHelper helper) {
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

    // ---------------------------------------------------------------------------------- regressions (M2 review lessons)

    /**
     * Reloaded in phase 2 before the plant frame: the new entity plays no phase clip, so the channels open at once
     * instead of waiting for a frame that never comes (they did, 43 ticks later, when the phase age started at 0).
     */
    @GameTest(template = "gametest/empty", batch = "motion_ash_reload", timeoutTicks = 2000)
    public static void afterAReloadInPhaseTwoTheChannelsOpenAtOnce(GameTestHelper helper) {
        Temple temple = Temple.create(helper, "motion_ash_reload");
        ServerPlayer player = temple.player(0.5, 14.5);
        player.setInvulnerable(true);
        AshswornWarden warden = temple.wake();
        warden.setNoAi(true);
        AshswornWarden[] loaded = {null};
        long[] at = {0L};
        helper.startSequence()
                .thenWaitUntil(() -> temple.awake(warden))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2, "phase 2"))
                .thenExecute(() -> {
                    helper.assertFalse(warden.channelsOpen(), "the plant frame is still to come");
                    CompoundTag tag = new CompoundTag();
                    helper.assertTrue(warden.save(tag), "saved");
                    warden.discard();
                    loaded[0] = (AshswornWarden) EntityType.create(tag, temple.level).orElseThrow();
                    helper.assertTrue(temple.level.addFreshEntity(loaded[0]), "loaded back");
                    helper.assertValueEqual(loaded[0].phase(), 2, "phase after the load");
                    at[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(loaded[0].channelsOpen(), "the channels open"))
                .thenExecute(() -> {
                    long waited = helper.getTick() - at[0];
                    helper.assertTrue(waited <= 20, "the channels waited " + waited + " ticks after the load");
                    temple.done(player);
                })
                .thenSucceed();
    }

    /**
     * The arena resets while he is stunned out of a grip string just before its handover: the next fight starts fresh,
     * without the slam that was due, a pause or a stand-still left over.
     */
    @GameTest(template = "gametest/empty", batch = "motion_ash_reset", timeoutTicks = 2000)
    public static void aResetDuringAStringLeavesNothingForTheNextFight(GameTestHelper helper) {
        Temple temple = Temple.create(helper, "motion_ash_reset");
        ServerPlayer player = temple.player(0.5, 14.5);
        player.setInvulnerable(true);
        AshswornWarden warden = temple.wake();
        warden.setNoAi(true);
        helper.startSequence()
                .thenWaitUntil(() -> temple.awake(warden))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && warden.mayStrike(), "phase 2"))
                .thenExecute(() -> {
                    warden.setTarget(player);
                    helper.assertTrue(warden.strike(AshswornAttack.GRAB_STRING, player), "the string starts");
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        warden.attackRunner().ticks() >= AshswornMotion.GRAB_HANDOVER - 1, "just before the handover"))
                .thenExecute(() -> warden.stun(200))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(warden.isStunned(), "stunned");
                    temple.arena.reset(temple.level);
                    Vec3 back = temple.arena.site().world(new Vec3(0.5, 0.0, 14.5));
                    player.teleportTo(back.x, back.y, back.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(temple.arena.wake(temple.level, false), "wakes again"))
                .thenWaitUntil(() -> temple.awake(warden))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertFalse(warden.isStunned(), "the stun is over");
                    helper.assertFalse(warden.attackRunner().isRunning(), "no slam left over from the string");
                    helper.assertTrue(warden.mayStrike(), "it may strike at once");
                    helper.assertFalse(warden.isSealOpen(), "the seal is shut");
                    helper.assertValueEqual(warden.phase(), 1, "phase");
                    temple.done(player);
                })
                .thenSucceed();
    }

    /**
     * The fight goal leaves the turning to the attack. The backhand does not track, so he must not turn at all while it
     * runs. Vanilla still ticks an every-tick goal on the odd tick after a strike made on a full tick (by
     * {@code tickCount + id}); without the guard the goal turned him there. Two backhands of each parity are checked:
     * one tick at his side (90 to 120 degrees off) holds his count of ticks behind and shifts the next one by a tick.
     */
    @GameTest(template = "gametest/empty", batch = "motion_ash_goal", timeoutTicks = 4000)
    public static void theFightGoalDoesNotTurnHimDuringHisBackhand(GameTestHelper helper) {
        Temple temple = Temple.create(helper, "motion_ash_goal");
        ServerPlayer player = temple.player(0.5, 14.5);
        player.setInvulnerable(true);
        AshswornWarden warden = temple.wake();
        int[] parities = {0, 0};
        int[] last = {-1};
        float[] yaw = {Float.NaN};
        boolean[] state = {false, false, false};
        helper.onEachTick(() -> {
            if (state[1] || warden.state() != WardenState.ACTIVE) {
                return;
            }
            if (!state[0]) {
                if (warden.phase() < 2) {
                    warden.setHealth(warden.getMaxHealth() * 0.6F);
                    return;
                }
                if (!warden.mayStrike()) {
                    return;
                }
                state[0] = true;
            }
            warden.setTarget(player);
            var runner = warden.attackRunner();
            if (runner.isRunning() && runner.current() == AshswornMotion.BACKHAND) {
                if (Float.isNaN(yaw[0])) {
                    last[0] = (warden.tickCount + warden.getId()) & 1;
                    parities[last[0]]++;
                    state[2] = parities[last[0]] >= 2 && parities[1 - last[0]] < 2;
                } else {
                    float turned = Math.abs(Mth.wrapDegrees(warden.getYRot() - yaw[0]));
                    helper.assertTrue(turned < 0.01F, "he turned " + turned + " on tick " + runner.ticks()
                            + " of a backhand (parity " + last[0] + ")");
                }
                yaw[0] = warden.getYRot();
                return;
            }
            yaw[0] = Float.NaN;
            if (runner.isRunning()) {
                // Another attack (a sweep at whoever stands at his side): let it run out.
                return;
            }
            if (parities[0] >= 2 && parities[1] >= 2) {
                state[1] = true;
                temple.done(player);
                helper.succeed();
                return;
            }
            if (state[2]) {
                state[2] = false;
                around(warden, player, 105.0F, 8.0);
                return;
            }
            // Keep behind him, where the backhand reaches (AshswornRhythm.reachesBehind), so he answers with it.
            around(warden, player, 180.0F, 8.0);
        });
    }

    /**
     * INT-M: what his fight goal picks hits a prey that stands still. Before each attack the prey is put straight ahead of
     * him (7.5 blocks: under the sweep's blade, so the slam; 9.2: mostly the sweep) and then left where it stands, so his
     * step of a block toward it counts. The bands were measured from where he stood after that step, so the sweep
     * passed over a prey at 7.5 (70 % of his picks there): four blows at 7.5 leave a pass on that code below 1 %. The
     * prey stands in place before he wakes, else his first pick is a grip at its spot by the door.
     */
    @GameTest(template = "gametest/empty", batch = "motion_ash_still", timeoutTicks = 4000)
    public static void whatHePicksHitsAPreyThatStandsStill(GameTestHelper helper) {
        Temple temple = Temple.create(helper, "motion_ash_still");
        ServerPlayer player = temple.player(0.5, 14.5);
        AshswornWarden warden = temple.wake();
        double[] distances = {7.5, 7.5, 7.5, 7.5, 9.2, 9.2, 9.2};
        int[] done = {0};
        float[] before = {Float.NaN};
        String[] attack = {""};
        boolean[] finished = {false};
        around(warden, player, 0.0F, distances[0]);
        helper.onEachTick(() -> {
            if (finished[0]) {
                return;
            }
            player.setOnGround(true);
            var runner = warden.attackRunner();
            if (warden.state() == WardenState.ACTIVE) {
                warden.setTarget(player);
            }
            if (runner.isRunning()) {
                if (Float.isNaN(before[0])) {
                    before[0] = player.getHealth();
                    attack[0] = runner.current().clip();
                }
                return;
            }
            if (!Float.isNaN(before[0])) {
                // A blow, not the ash or the embers of the last one (1 a time): those are below a tenth of a blow.
                helper.assertTrue(player.getHealth() <= before[0] - BLOW_FLOOR, "attack " + (done[0] + 1) + " (" + attack[0]
                        + ") from " + distances[done[0]] + " missed a prey that stood still");
                before[0] = Float.NaN;
                if (++done[0] == distances.length) {
                    finished[0] = true;
                    temple.done(player);
                    helper.succeed();
                    return;
                }
            }
            player.setHealth(player.getMaxHealth());
            player.clearFire();
            around(warden, player, 0.0F, distances[done[0]]);
        });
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
            AshswornGameTests.around(warden, player, angle, distance);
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

    /** Puts {@code player} {@code distance} out at {@code angle} degrees from his facing (positive: his left). */
    private static void around(AshswornWarden warden, ServerPlayer player, float angle, double distance) {
        float yaw = (warden.getYRot() - angle) * Mth.DEG_TO_RAD;
        player.teleportTo(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
    }

    private static void clear(ServerLevel level, BoundingBox box) {
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    /** A registered arena on the stage, high above the test position, with the warden as its statue. */
    private record Temple(GameTestHelper helper, ServerLevel level, WardenArena arena) {
        static Temple create(GameTestHelper helper, String name) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
            STAGE.build(new TempleCanvas(level, site, STAGE.layout(), site.world(STAGE.layout().bounds()),
                    level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
            WardenArena arena = WardenArenas.of(level).add(level, "gametest_" + name, WardenKind.ASH, DEFINITION, site);
            Temple temple = new Temple(helper, level, arena);
            // The arena reaches past the test's own chunks; without a ticket the warden there may not tick for a while.
            temple.force(true);
            return temple;
        }

        private void force(boolean forced) {
            BlockPos middle = arena.site().origin();
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    level.setChunkForced((middle.getX() >> 4) + x, (middle.getZ() >> 4) + z, forced);
                }
            }
        }

        ServerPlayer player(double x, double z) {
            ServerPlayer player = GameTestPlayers.survival(helper);
            Vec3 at = arena.site().world(new Vec3(x, 0.0, z));
            player.teleportTo(at.x, at.y, at.z);
            // A mock player is never ticked by a connection, so its spawn protection would never run out.
            for (int i = 0; i <= 60; i++) {
                player.tick();
            }
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            player.setHealth(400.0F);
            return player;
        }

        AshswornWarden wake() {
            helper.assertTrue(arena.wake(level, false), "wakes");
            return (AshswornWarden) arena.warden(level);
        }

        void awake(AshswornWarden warden) {
            helper.assertTrue(warden.state() == WardenState.ACTIVE, "not awake: " + warden.state());
        }

        void done(ServerPlayer... players) {
            arena.reset(level);
            var warden = arena.warden(level);
            WardenArenas.of(level).remove(level, arena.id());
            if (warden != null) {
                warden.discard();
            }
            for (ServerPlayer player : players) {
                GameTestPlayers.remove(helper, player);
            }
            // The stage must not stay as a roof over the tests beside it.
            clear(level, arena.site().world(STAGE.layout().bounds()));
            force(false);
        }
    }

    /** The arena of the temple without its walls: a basalt floor with a bed for the channels, and the four pedestals. */
    private static final class Stage implements TempleDesign {
        private final TempleLayout real = new AshswornTemple().layout();
        private final TempleLayout layout = new TempleLayout(
                new BoundingBox(-STAGE_HALF, -2, -STAGE_HALF, STAGE_HALF, 16, STAGE_HALF),
                real.arena(), real.statue(), real.pedestals(), List.of(), real.restore(), List.of(), real.exit());

        @Override
        public TempleLayout layout() {
            return layout;
        }

        @Override
        public void build(TempleCanvas canvas) {
            canvas.fill(-STAGE_HALF, 0, -STAGE_HALF, STAGE_HALF, 16, STAGE_HALF, Blocks.AIR.defaultBlockState());
            // Two layers: the channels break the top one open, and their lava must not fall onto the tests below.
            canvas.fill(-STAGE_HALF, -2, -STAGE_HALF, STAGE_HALF, -1, STAGE_HALF, Blocks.SMOOTH_BASALT.defaultBlockState());
            for (BlockPos pedestal : layout.pedestals()) {
                canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(),
                        ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
            }
        }
    }
}
