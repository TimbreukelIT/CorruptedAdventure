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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunAttack;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWarden;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWardenContent;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWardenMotion;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWardenTimings;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.sun.SunTemple;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape;

import java.util.List;
import java.util.function.IntPredicate;

/**
 * The Sun Warden's fight on a bare stage with the temple's measures (floor, pillars, pedestals), high above the test
 * area: its attacks, the arena of phase 2 with the dew wave, the closing storm and the seal heart. The temple itself is
 * checked by {@code SunTempleShapeTest}; one test here builds its arena slice for the pedestals and gates.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SunWardenGameTests {
    private static final int HEIGHT = 60;
    private static final TempleDesign STAGE = new Stage();
    private static final WardenDefinition DEFINITION =
            new WardenDefinition(() -> SunWardenContent.SUN_WARDEN.get(), () -> STAGE);

    private SunWardenGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = "sun_warden_attacks", timeoutTicks = 3000)
    public static void itsAttacksReachAFighterInTheArena(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "sun_attacks");
        ServerPlayer player = setup.player(0.5, 7.5);
        SunWarden warden = setup.wake();
        float[] health = {player.getHealth()};
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> health[0] = player.getHealth())
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < health[0], "no hit yet"))
                .thenExecute(() -> setup.done(player))
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = "sun_warden_dunes", timeoutTicks = 3000)
    public static void phaseTwoBringsDownPillarsAndRaisesDunesThatTheDewSweepsAway(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "sun_dunes");
        ServerPlayer player = setup.player(0.5, 7.5);
        player.setInvulnerable(true);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        int[] falling = SunTempleShape.pillars()[SunTempleShape.fallingPillars()[0]];
        int[] standing = SunTempleShape.pillars()[0];
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> {
                    helper.assertFalse(warden.sendDewWave(setup.arena.pedestal(0), 0), "no dew wave in phase 1");
                    warden.setHealth(warden.getMaxHealth() * 0.6F);
                })
                .thenWaitUntil(() -> helper.assertTrue(setup.block(falling[0], 3, falling[1]).isAir(), "a pillar falls"))
                .thenExecuteAfter(30, () -> {
                    helper.assertValueEqual(warden.phase(), 2, "phase");
                    helper.assertFalse(setup.block(standing[0], 3, standing[1]).isAir(), "the others stand");
                    helper.assertTrue(setup.dunes() > 50, "dunes on the floor: " + setup.dunes());
                    helper.assertTrue(warden.sendDewWave(setup.arena.pedestal(0), 0), "dew wave");
                    helper.assertTrue(warden.isStunned(), "stunned");
                    helper.assertTrue(warden.isHeartExposed(), "heart bare while stunned");
                    helper.assertFalse(warden.sendDewWave(setup.arena.pedestal(0), 0), "once per pedestal");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(setup.dunes(), 0, "dunes swept away"))
                .thenExecute(() -> setup.arena.reset(setup.level))
                // The arena puts its blocks back a bit per tick.
                .thenWaitUntil(() -> helper.assertFalse(setup.block(falling[0], 3, falling[1]).isAir(), "pillar restored"))
                .thenExecute(() -> setup.done(player))
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = "sun_warden_storm", timeoutTicks = 3000)
    public static void inPhaseThreeTheStormClosesInAndTheHeartTakesDouble(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "sun_storm");
        ServerPlayer player = setup.player(0.5, 20.5);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        float[] seen = new float[1];
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && !warden.isChangingPhase(), "phase 2"))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.25F))
                .thenWaitUntil(() -> helper.assertTrue(warden.stormRadius() > 0.0F && !warden.isChangingPhase(), "phase 3"))
                .thenExecute(() -> {
                    seen[0] = warden.stormRadius();
                    helper.assertValueEqual(warden.phase(), 3, "phase");
                    helper.assertTrue(seen[0] <= SunTempleShape.FLOOR_RADIUS, "storm wall: " + seen[0]);
                })
                .thenWaitUntil(() -> helper.assertTrue(warden.stormRadius() < seen[0] - 0.5F
                        && player.getHealth() < player.getMaxHealth(), "it closes in and hurts outside"))
                .thenExecute(() -> {
                    helper.assertTrue(warden.isHeartExposed(), "heart bare");
                    float before = warden.getHealth();
                    warden.invulnerableTime = 0;
                    warden.hurt(setup.level.damageSources().playerAttack(player), 20.0F);
                    float body = before - warden.getHealth();
                    before = warden.getHealth();
                    warden.invulnerableTime = 0;
                    warden.hurtHeart(setup.level.damageSources().playerAttack(player), 20.0F);
                    float heart = before - warden.getHealth();
                    helper.assertTrue(body > 0.0F && heart > body * 1.7F, "body " + body + ", heart " + heart);
                    setup.done(player);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ motion (M2)

    /** The low sweep hits where the glaive passes, tick by tick: its glaive side first, the far side last, not under it. */
    @GameTest(template = "gametest/empty", batch = "motion_sun", timeoutTicks = 3000)
    public static void theSweepHitsWhereTheGlaivePasses(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun");
        ServerPlayer under = setup.player(0.5, 5.5);
        ServerPlayer glaiveSide = setup.player(4.5, 7.5);
        ServerPlayer farSide = setup.player(-4.5, 7.5);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        float full = under.getMaxHealth();
        setup.fight(warden, () -> {
            setup.around(warden, under, 0.0F, 5.0);
            setup.around(warden, glaiveSide, 70.0F, 9.8);
            setup.around(warden, farSide, -60.0F, 9.8);
            helper.assertTrue(warden.strike(SunAttack.SWEEP, under), "the sweep starts");
        }, t -> {
            int blow = SunWardenMotion.SWEEP.activeStart();
            if (t == blow - 1) {
                helper.assertTrue(glaiveSide.getHealth() == full && farSide.getHealth() == full, "no hit before " + blow);
            } else if (t == blow) {
                helper.assertTrue(glaiveSide.getHealth() < full, "its glaive side is hit on " + blow);
                helper.assertTrue(farSide.getHealth() == full, "the far side not yet on " + blow);
            } else if (t == SunWardenMotion.SWEEP.activeEnd()) {
                helper.assertTrue(farSide.getHealth() < full, "the far side is hit on the last tick");
            } else if (t < 0) {
                helper.assertTrue(under.getHealth() == full, "under the blade nobody is hit");
                setup.done(under, glaiveSide, farSide);
                return true;
            }
            return false;
        });
    }

    /** From phase 2 the sweep opens a string: the backhand takes over on the handover tick, without a pause. */
    @GameTest(template = "gametest/empty", batch = "motion_sun_string", timeoutTicks = 3000)
    public static void fromPhaseTwoTheSweepHandsOverToTheBackhand(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun_string");
        ServerPlayer player = setup.player(0.5, 7.5);
        player.setInvulnerable(true);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        long[] started = {-1L};
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && warden.mayStrike(), "phase 2"))
                .thenExecute(() -> {
                    setup.around(warden, player, 0.0F, 9.0);
                    warden.setTarget(player);
                    helper.assertTrue(warden.strike(SunAttack.SWEEP_STRING, player), "the string starts");
                    started[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        warden.attackRunner().current() == SunWardenMotion.SWEEP_RETURN, "the backhand"))
                .thenExecute(() -> {
                    helper.assertValueEqual(helper.getTick() - started[0], (long) SunWardenMotion.STRING_HANDOVER,
                            "ticks to the backhand");
                    helper.assertValueEqual(warden.attackRunner().ticks(), 0, "the backhand's first tick");
                })
                .thenWaitUntil(() -> helper.assertFalse(warden.attackRunner().isRunning(), "the string ends"))
                .thenExecute(() -> setup.done(player))
                .thenSucceed();
    }

    /** A stun breaks the sweep off before it lands; after the stun it rises before it may strike again. */
    @GameTest(template = "gametest/empty", batch = "motion_sun_stun", timeoutTicks = 3000)
    public static void aStunBreaksTheSweepAndItRisesBeforeItStrikes(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun_stun");
        ServerPlayer player = setup.player(4.5, 7.5);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        float full = player.getMaxHealth();
        int[] risen = {-1};
        setup.fight(warden, () -> {
            setup.around(warden, player, 70.0F, 9.8);
            helper.assertTrue(warden.strike(SunAttack.SWEEP, player), "the sweep starts");
        }, t -> {
            if (t == 10) {
                warden.stun(30);
                helper.assertFalse(warden.attackRunner().isRunning(), "the stun breaks the sweep off");
            } else if (t < 0 && !warden.isStunned()) {
                helper.assertTrue(player.getHealth() == full, "no hit after the stun");
                if (risen[0] < 0) {
                    risen[0] = (int) helper.getTick();
                    helper.assertFalse(warden.mayStrike(), "it rises first");
                } else if (warden.mayStrike()) {
                    long rising = helper.getTick() - risen[0];
                    helper.assertTrue(Math.abs(rising - SunWardenTimings.RISE) <= 1, "rising took " + rising);
                    setup.done(player);
                    return true;
                }
            }
            return false;
        });
    }

    /** A reload in phase 3 (a new entity from its saved data) misses the break frame; the arena still catches up. */
    @GameTest(template = "gametest/empty", batch = "motion_sun_reload", timeoutTicks = 3000)
    public static void afterAReloadInPhaseThreeTheStormStillClosesIn(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun_reload");
        ServerPlayer player = setup.player(0.5, 20.5);
        player.setInvulnerable(true);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        SunWarden[] loaded = {null};
        float[] seen = {0.0F};
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && !warden.isChangingPhase(), "phase 2"))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.25F))
                .thenWaitUntil(() -> helper.assertTrue(warden.stormRadius() > 0.0F && !warden.isChangingPhase(), "phase 3"))
                .thenExecute(() -> {
                    CompoundTag tag = new CompoundTag();
                    helper.assertTrue(warden.save(tag), "saved");
                    warden.discard();
                    loaded[0] = (SunWarden) EntityType.create(tag, setup.level).orElseThrow();
                    helper.assertTrue(setup.level.addFreshEntity(loaded[0]), "loaded back");
                    helper.assertValueEqual(loaded[0].phase(), 3, "phase after the load");
                    helper.assertValueEqual(loaded[0].stormRadius(), 0.0F, "storm of the new entity");
                })
                .thenWaitUntil(() -> helper.assertTrue(loaded[0].stormRadius() > 0.0F, "the storm is back"))
                .thenExecute(() -> seen[0] = loaded[0].stormRadius())
                .thenWaitUntil(() -> helper.assertTrue(loaded[0].stormRadius() < seen[0] - 0.5F, "and closes in"))
                .thenExecute(() -> setup.done(player))
                .thenSucceed();
    }

    /**
     * INT-M: a reload in the change to phase 2, before its break frame, still brings the pillars down (the change itself
     * is not saved), and a spent dew wave stays spent over a reload.
     */
    @GameTest(template = "gametest/empty", batch = "motion_sun_reload_change", timeoutTicks = 3000)
    public static void aReloadInThePhaseChangeStillBringsThePillarsDown(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun_reload_change");
        ServerPlayer player = setup.player(0.5, 20.5);
        player.setInvulnerable(true);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        int[] falling = SunTempleShape.pillars()[SunTempleShape.fallingPillars()[0]];
        SunWarden[] loaded = {null};
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.6F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && warden.isChangingPhase(), "changing"))
                .thenExecute(() -> {
                    helper.assertFalse(setup.block(falling[0], 3, falling[1]).isAir(), "before the break frame");
                    loaded[0] = reload(helper, setup, warden);
                    helper.assertFalse(loaded[0].isChangingPhase(), "the change is not saved");
                })
                .thenWaitUntil(() -> helper.assertTrue(setup.block(falling[0], 3, falling[1]).isAir(), "the pillar falls"))
                .thenExecute(() -> {
                    helper.assertTrue(loaded[0].sendDewWave(setup.arena.pedestal(0), 0), "dew wave");
                    SunWarden again = reload(helper, setup, loaded[0]);
                    helper.assertFalse(again.sendDewWave(setup.arena.pedestal(0), 0), "still spent after a reload");
                    setup.done(player);
                })
                .thenSucceed();
    }

    private static SunWarden reload(GameTestHelper helper, Setup setup, SunWarden warden) {
        CompoundTag tag = new CompoundTag();
        helper.assertTrue(warden.save(tag), "saved");
        warden.discard();
        SunWarden loaded = (SunWarden) EntityType.create(tag, setup.level).orElseThrow();
        helper.assertTrue(setup.level.addFreshEntity(loaded), "loaded back");
        return loaded;
    }

    /** The arena resets while it is stunned: the next fight starts without a rise (no 24 ticks standing still). */
    @GameTest(template = "gametest/empty", batch = "motion_sun_reset", timeoutTicks = 3000)
    public static void aResetDuringAStunLeavesNoRiseForTheNextFight(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun_reset");
        ServerPlayer player = setup.player(0.5, 7.5);
        player.setInvulnerable(true);
        SunWarden warden = setup.wake();
        warden.setNoAi(true);
        helper.startSequence()
                .thenWaitUntil(() -> setup.awake(warden))
                .thenExecute(() -> warden.stun(200))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(warden.isStunned(), "stunned");
                    setup.arena.reset(setup.level);
                    Vec3 at = setup.arena.site().world(new Vec3(0.5, 0.0, 7.5));
                    player.teleportTo(at.x, at.y, at.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(setup.arena.wake(setup.level, false), "wakes again"))
                .thenWaitUntil(() -> setup.awake(warden))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(warden.mayStrike(), "it may strike at once (no rise)");
                    setup.done(player);
                })
                .thenSucceed();
    }

    /**
     * The fight goal leaves the turning to the attack. A rear strike does not track, so it must not turn at all. Vanilla
     * still ticks an every-tick goal on the odd tick after a strike made on a full tick (by {@code tickCount + id}), which
     * turned it before the guard. Its rear strikes come in cycles of even length, so one tick at its side shifts the
     * next one; two strikes of each parity are checked.
     */
    @GameTest(template = "gametest/empty", batch = "motion_sun_goal", timeoutTicks = 4000)
    public static void theFightGoalDoesNotTurnItDuringItsAttack(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_sun_goal");
        ServerPlayer player = setup.player(0.5, 7.5);
        player.setInvulnerable(true);
        SunWarden warden = setup.wake();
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
            var runner = warden.attackRunner();
            if (runner.isRunning() && runner.current() == SunWardenMotion.REAR_STRIKE) {
                if (Float.isNaN(yaw[0])) {
                    last[0] = (warden.tickCount + warden.getId()) & 1;
                    parities[last[0]]++;
                    // Shift the next strike by a tick when this parity is done and the other is not.
                    state[2] = parities[last[0]] >= 2 && parities[1 - last[0]] < 2;
                } else {
                    float turned = Math.abs(Mth.wrapDegrees(warden.getYRot() - yaw[0]));
                    helper.assertTrue(turned < 0.01F, "it turned " + turned + " on tick " + runner.ticks()
                            + " of a rear strike (parity " + last[0] + ")");
                }
                yaw[0] = warden.getYRot();
                return;
            }
            yaw[0] = Float.NaN;
            if (parities[0] >= 2 && parities[1] >= 2) {
                state[1] = true;
                setup.done(player);
                helper.succeed();
                return;
            }
            if (state[2]) {
                // One tick at its side (90 to 120 degrees off): its count of ticks behind holds, the strike comes a tick later.
                state[2] = false;
                setup.around(warden, player, 105.0F, 6.0);
                return;
            }
            // Keep behind it, so it answers with the rear strike.
            setup.around(warden, player, 180.0F, 6.0);
        });
    }

    @GameTest(template = "gametest/empty", batch = "sun_warden_temple", timeoutTicks = 100)
    public static void theTempleBuildsItsPedestalsAndAnOpenArena(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        SunTemple temple = new SunTemple();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT + 40, 1)), Direction.EAST);
        // Only the arena slice: the whole temple with its canyon is far larger than a test area.
        BoundingBox slice = site.world(new BoundingBox(-34, -2, -34, 34, 8, 34));
        temple.build(new TempleCanvas(level, site, temple.layout(), slice,
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
        for (BlockPos pedestal : temple.layout().pedestals()) {
            helper.assertTrue(level.getBlockState(site.world(pedestal)).is(ModWardens.SEAL_PEDESTAL.get()), "pedestal");
        }
        for (TempleLayout.Gate gate : temple.layout().gates()) {
            BoundingBox box = gate.box();
            helper.assertTrue(level.getBlockState(site.world(0, box.minY(), box.minZ())).isAir(), "open gate " + box);
        }
        helper.assertFalse(level.getBlockState(site.world(0, -1, 10)).isAir(), "floor");
        helper.assertTrue(level.getBlockState(site.world(temple.layout().statue())).isAir(), "room for the statue");
        clear(level, slice);
        helper.succeed();
    }

    private static void clear(ServerLevel level, BoundingBox box) {
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private record Setup(GameTestHelper helper, ServerLevel level, WardenArena arena) {
        static Setup create(GameTestHelper helper, String name) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
            STAGE.build(new TempleCanvas(level, site, STAGE.layout(), site.world(STAGE.layout().bounds()),
                    level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
            WardenArena arena = WardenArenas.of(level).add(level, "gametest_" + name, WardenKind.SUN, DEFINITION, site);
            Setup setup = new Setup(helper, level, arena);
            // The arena reaches past the test's own chunks; without a ticket the warden there may not tick for a while.
            setup.force(true);
            return setup;
        }

        private void force(boolean forced) {
            BlockPos middle = arena.site().origin();
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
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
            // Enough health to stand through the fight.
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            player.setHealth(400.0F);
            return player;
        }

        /** The wake is over; the first ticks of a far test area may come late. */
        void awake(SunWarden warden) {
            helper.assertTrue(warden.state() == WardenState.ACTIVE, "not awake: " + warden.state());
        }

        SunWarden wake() {
            helper.assertTrue(arena.wake(level, false), "wakes");
            return (SunWarden) arena.warden(level);
        }

        /** A block of the temple shape's frame (the temple's turned half round). */
        net.minecraft.world.level.block.state.BlockState block(int x, int y, int z) {
            return level.getBlockState(arena.site().world(-x, y, -z));
        }

        int dunes() {
            int count = 0;
            int floor = (int) SunTempleShape.FLOOR_RADIUS;
            for (int x = -floor; x <= floor; x++) {
                for (int z = -floor; z <= floor; z++) {
                    if (block(x, 0, z).is(SunWardenContent.DUNE_SAND.get())) {
                        count++;
                    }
                }
            }
            return count;
        }

        /** Puts {@code player} {@code distance} out at {@code angle} degrees from its facing (positive: its left). */
        void around(SunWarden warden, ServerPlayer player, float angle, double distance) {
            float yaw = (warden.getYRot() - angle) * Mth.DEG_TO_RAD;
            player.teleportTo(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
        }

        /**
         * Once it is awake, {@code start} starts an attack; then {@code each} gets the attack's tick once a tick (-1 when
         * none runs) until it returns true, and the test succeeds.
         */
        void fight(SunWarden warden, Runnable start, IntPredicate each) {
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

    /** The arena of the temple without its walls: floor, the eight pillars and the four pedestals. */
    private static final class Stage implements TempleDesign {
        private final TempleLayout real = new SunTemple().layout();
        private final TempleLayout layout = new TempleLayout(new BoundingBox(-26, -2, -26, 26, 16, 26),
                real.arena(), real.statue(), real.pedestals(), List.of(), real.restore(), List.of(), real.exit());

        @Override
        public TempleLayout layout() {
            return layout;
        }

        @Override
        public void build(TempleCanvas canvas) {
            canvas.fill(-26, 0, -26, 26, 16, 26, Blocks.AIR.defaultBlockState());
            canvas.fill(-26, -1, -26, 26, -1, 26, Blocks.SMOOTH_STONE.defaultBlockState());
            for (int i = 0; i < SunTempleShape.pillars().length; i++) {
                int[] pillar = SunTempleShape.pillars()[i];
                canvas.fill(-pillar[0] - 1, 0, -pillar[1] - 1, -pillar[0] + 1, SunTempleShape.pillarHeight(i) - 1,
                        -pillar[1] + 1, Blocks.SANDSTONE.defaultBlockState());
            }
            for (BlockPos pedestal : layout.pedestals()) {
                canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(),
                        ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
            }
        }
    }
}
