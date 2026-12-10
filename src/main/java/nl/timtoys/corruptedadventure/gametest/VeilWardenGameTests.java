package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilAction;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilAttack;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilBlade;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilWardenMotion;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

/**
 * The Veil Warden in its real cloister, built high above the test area: its blows land, in phase 2 it is only solid in a
 * pedestal's light, phase 3 drops the middle strip and opens the core, and giving up puts the floor back.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VeilWardenGameTests {
    private static final int HEIGHT = 80;
    /** Height between the cloisters of the motion tests. */
    private static final int STOREY = 40;

    private VeilWardenGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = "veil_warden", timeoutTicks = 6000)
    public static void theFightRunsThroughItsThreePhasesAndTheCourtyardComesBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TempleDesign temple = WardenKind.VEIL.temple();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
        temple.build(new TempleCanvas(level, site, temple.layout(), site.world(temple.layout().protect().get(0)),
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
        WardenArena arena = WardenArenas.of(level).add(level, "gametest_veil", WardenKind.VEIL, site);
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(level.getBlockState(arena.pedestal(i)).getBlock() instanceof SealPedestalBlock, "pedestal " + i);
        }
        BlockPos strip = site.world(0, -1, 5);
        BlockPos plinth = site.world(0, -1, 0);
        int[] broken = VeilCloisterLayout.BREAKING_PILLARS[0];
        BlockPos pillar = site.world(broken[0], 2, broken[1]);
        helper.assertTrue(level.getBlockState(pillar).is(Blocks.QUARTZ_PILLAR), "the pillar stands");

        // The courtyard is far wider than what a test keeps ticking: without this the warden freezes at the edge.
        force(level, site, true);
        ServerPlayer player = GameTestPlayers.survival(helper);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        player.setHealth(1000.0F);
        Vec3 start = site.world(new Vec3(0.0, 0.0, 6.0));
        player.teleportTo(start.x, start.y, start.z);
        TheVeilWarden[] awake = new TheVeilWarden[1];
        helper.startSequence()
                // The test server runs ahead of chunk loading: a warden that walks into a chunk that does not tick yet freezes.
                .thenWaitUntil(() -> helper.assertTrue(ticking(level, site), "the court ticks"))
                .thenExecute(() -> {
                    helper.assertTrue(arena.wake(level, false), "wakes");
                    awake[0] = (TheVeilWarden) arena.warden(level);
                })
                .thenWaitUntil(() -> helper.assertTrue(awake[0].state() == WardenState.ACTIVE, "active"))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < 1000.0F, "a blow lands"))
                .thenExecute(() -> awake[0].setHealth(awake[0].getMaxHealth() * 0.5F))
                .thenExecuteAfter(2, () -> helper.assertValueEqual(awake[0].phase(), 2, "phase"))
                // Waiting on the warden itself: forced chunks do not tick it from the first game tick on.
                .thenWaitUntil(() -> helper.assertFalse(awake[0].isChangingPhase(), "phase 2 settles"))
                .thenExecute(() -> {
                    awake[0].stun(40);
                    awake[0].setVeiled(false);
                    helper.assertFalse(hit(level, player, awake[0], site, 0.0, 16.0), "only mist outside the light");
                    helper.assertTrue(hit(level, player, awake[0], site, VeilCloisterLayout.PEDESTAL,
                            VeilCloisterLayout.PEDESTAL - 3), "solid in a pedestal's light");
                    awake[0].setHealth(awake[0].getMaxHealth() * 0.25F);
                })
                .thenWaitUntil(() -> helper.assertTrue(awake[0].phase() == 3, "phase 3"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(level.getBlockState(strip).isAir(), "the strip fell");
                    helper.assertTrue(level.getBlockState(pillar).isAir(), "the pillar broke");
                    helper.assertFalse(awake[0].isChangingPhase(), "phase 3 settles");
                })
                .thenExecute(() -> {
                    helper.assertFalse(level.getBlockState(plinth).isAir(), "the plinth stays");
                    awake[0].stun(40);
                    awake[0].invulnerableTime = 0;
                    float before = awake[0].getHealth();
                    helper.assertTrue(awake[0].getParts()[0].hurt(level.damageSources().playerAttack(player), 10.0F), "core");
                    float core = before - awake[0].getHealth();
                    awake[0].invulnerableTime = 0;
                    before = awake[0].getHealth();
                    awake[0].hurt(level.damageSources().playerAttack(player), 10.0F);
                    helper.assertTrue(core > (before - awake[0].getHealth()) * 1.5F, "the core takes double");
                    player.kill();
                })
                .thenWaitUntil(() -> helper.assertTrue(arena.isIdle() && !arena.isRestoring(), "given up and restored"))
                .thenExecuteAfter(5, () -> {
                    helper.assertFalse(level.getBlockState(strip).isAir(), "floor back");
                    helper.assertTrue(level.getBlockState(pillar).is(Blocks.QUARTZ_PILLAR), "pillar back");
                    helper.assertValueEqual(awake[0].state(), WardenState.SLEEPING, "asleep");
                    WardenArenas.of(level).remove(level, arena.id());
                    awake[0].discard();
                    GameTestPlayers.remove(helper, player);
                    force(level, site, false);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ motion (M1)

    /**
     * The sweep hits where the sword passes, tick by tick: its sword side first, the far side last; under the blade the
     * arm catches you, a lighter blow.
     */
    @GameTest(template = "gametest/empty", batch = "motion_veil", timeoutTicks = 3000)
    public static void theSweepHitsWhereTheSwordPasses(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil", 1);
        ServerPlayer under = setup.player();
        ServerPlayer swordSide = setup.player();
        ServerPlayer farSide = setup.player();
        TheVeilWarden[] warden = new TheVeilWarden[1];
        VeilBlade first = VeilWardenMotion.SWEEP_BLADE.getFirst();
        VeilBlade last = VeilWardenMotion.SWEEP_BLADE.getLast();
        float full = under.getMaxHealth();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ticking(setup.level, setup.site), "the court ticks"))
                .thenExecute(() -> warden[0] = setup.wake())
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenExecute(() -> {
                    setup.standClear(warden[0]);
                    setup.around(warden[0], under, 0.0F, 2.5);
                    setup.around(warden[0], swordSide, middle(first), first.tipDist() - 1.5);
                    setup.around(warden[0], farSide, middle(last), last.tipDist() - 1.5);
                    helper.assertTrue(warden[0].strike(VeilAttack.SWEEP, under), "the sweep starts");
                })
                .thenExecuteFor(VeilWardenMotion.SWEEP.recoveryEnd() + VeilWardenMotion.SWEEP.blendIn() + 2, () -> {
                    int t = warden[0].attackRunner().ticks() - VeilWardenMotion.SWEEP.blendIn();
                    int blow = VeilWardenMotion.SWEEP.activeStart();
                    if (warden[0].attackRunner().isRunning() && t < blow) {
                        helper.assertTrue(swordSide.getHealth() == full && farSide.getHealth() == full, "no hit before " + blow);
                    } else if (t == blow) {
                        helper.assertTrue(swordSide.getHealth() < full, "its sword side is hit on " + blow);
                        helper.assertTrue(farSide.getHealth() == full, "the far side not yet on " + blow);
                    }
                })
                .thenExecute(() -> {
                    helper.assertTrue(farSide.getHealth() < full, "the far side is hit by the end");
                    helper.assertTrue(under.getHealth() < full, "under the blade the arm catches you");
                    helper.assertTrue(full - under.getHealth() < full - swordSide.getHealth(),
                            "a lighter blow than the blade's: " + under.getHealth() + " / " + swordSide.getHealth());
                    setup.done(warden[0], under, swordSide, farSide);
                })
                .thenSucceed();
    }

    /** In phase 2 the strike out of the mist hands over to the sweep on its handover tick, without a pause. */
    @GameTest(template = "gametest/empty", batch = "motion_veil_string", timeoutTicks = 3000)
    public static void inPhaseTwoTheStrikeHandsOverToTheSweep(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil_string", 2);
        ServerPlayer player = setup.player();
        player.setInvulnerable(true);
        TheVeilWarden[] warden = new TheVeilWarden[1];
        long[] started = {-1L};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ticking(setup.level, setup.site), "the court ticks"))
                .thenExecute(() -> warden[0] = setup.wake())
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenExecute(() -> warden[0].setHealth(warden[0].getMaxHealth() * 0.5F))
                .thenWaitUntil(() -> helper.assertTrue(warden[0].phase() == 2 && warden[0].mayStrike(), "phase 2"))
                .thenExecute(() -> {
                    setup.standClear(warden[0]);
                    setup.around(warden[0], player, 0.0F, 4.0);
                    warden[0].setTarget(player);
                    helper.assertTrue(warden[0].strike(VeilAttack.STRIKE, player), "the strike starts");
                    started[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        warden[0].attackRunner().current() == VeilWardenMotion.SWEEP, "the sweep follows"))
                .thenExecute(() -> {
                    helper.assertValueEqual(helper.getTick() - started[0], (long) VeilWardenMotion.STRIKE_HANDOVER,
                            "ticks to the sweep");
                    helper.assertValueEqual(warden[0].attackRunner().ticks(), 0, "the sweep's first tick");
                })
                .thenWaitUntil(() -> helper.assertFalse(warden[0].attackRunner().isRunning(), "the string ends"))
                .thenExecute(() -> setup.done(warden[0], player))
                .thenSucceed();
    }

    /** In phase 3 the rage sweep hands over to the slam, which stays out of the fallen strip. */
    @GameTest(template = "gametest/empty", batch = "motion_veil_rage", timeoutTicks = 4000)
    public static void inPhaseThreeTheRageSweepHandsOverToTheSlam(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil_rage", 3);
        ServerPlayer player = setup.player();
        player.setInvulnerable(true);
        TheVeilWarden[] warden = new TheVeilWarden[1];
        long[] started = {-1L};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ticking(setup.level, setup.site), "the court ticks"))
                .thenExecute(() -> warden[0] = setup.wake())
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenExecute(() -> warden[0].setHealth(warden[0].getMaxHealth() * 0.25F))
                .thenWaitUntil(() -> helper.assertTrue(warden[0].phase() == 3 && warden[0].mayStrike(), "phase 3"))
                .thenExecute(() -> {
                    // On the strip's edge, its prey down in the pit across it: its steps must stop at the edge.
                    Vec3 edge = setup.site.world(new Vec3(-5.2, 0.0, 0.0));
                    warden[0].teleportTo(edge.x, edge.y, edge.z);
                    Vec3 pit = setup.site.world(new Vec3(-0.2, 0.0, 3.0));
                    player.teleportTo(pit.x, pit.y, pit.z);
                    warden[0].setTarget(player);
                })
                .thenExecuteFor(30, () -> warden[0].turnToward(player.getX(), player.getZ(), 20.0F))
                .thenExecute(() -> {
                    helper.assertTrue(warden[0].strike(VeilAttack.SWEEP_RAGE, player), "the rage sweep starts");
                    started[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        warden[0].attackRunner().current() == VeilWardenMotion.SLAM, "the slam follows"))
                .thenExecute(() -> helper.assertValueEqual(helper.getTick() - started[0],
                        (long) VeilWardenMotion.RAGE_HANDOVER, "ticks to the slam"))
                .thenWaitUntil(() -> helper.assertFalse(warden[0].attackRunner().isRunning(), "the string ends"))
                .thenExecute(() -> {
                    Vec3 local = setup.site.local(warden[0].position());
                    helper.assertTrue(Math.abs(local.x) > VeilCloisterLayout.COLLAPSE_HALF_X + 0.5,
                            "its steps keep it off the strip: " + local);
                    setup.done(warden[0], player);
                })
                .thenSucceed();
    }

    /**
     * A reload in phase 3 (a new entity from its saved data) misses the break frame on which the strip falls; it still
     * knows the pit is open and holds its height over it.
     */
    @GameTest(template = "gametest/empty", batch = "motion_veil_reload", timeoutTicks = 3000)
    public static void afterAReloadInPhaseThreeItStillHoldsOverThePit(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil_reload", 4);
        ServerPlayer player = setup.player();
        player.setInvulnerable(true);
        TheVeilWarden[] warden = new TheVeilWarden[2];
        BlockPos strip = setup.site.world(0, -1, 5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ticking(setup.level, setup.site), "the court ticks"))
                .thenExecute(() -> warden[0] = setup.wake())
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenExecute(() -> warden[0].setHealth(warden[0].getMaxHealth() * 0.25F))
                .thenWaitUntil(() -> helper.assertTrue(warden[0].phase() == 3 && !warden[0].isChangingPhase()
                        && setup.level.getBlockState(strip).isAir(), "phase 3, the strip fallen"))
                .thenExecute(() -> {
                    Vec3 over = setup.site.world(new Vec3(0.5, 0.0, 5.5));
                    warden[0].teleportTo(over.x, over.y, over.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(warden[0].isNoGravity(), "it holds over the pit"))
                .thenExecute(() -> {
                    CompoundTag tag = new CompoundTag();
                    helper.assertTrue(warden[0].save(tag), "saved");
                    warden[0].discard();
                    warden[1] = (TheVeilWarden) EntityType.create(tag, setup.level).orElseThrow();
                    helper.assertTrue(setup.level.addFreshEntity(warden[1]), "loaded back");
                    helper.assertValueEqual(warden[1].phase(), 3, "phase after the load");
                })
                .thenIdle(20)
                .thenExecute(() -> {
                    helper.assertTrue(warden[1].isNoGravity(), "after the load it still holds over the pit");
                    helper.assertTrue(warden[1].coreOpen(), "and its core is open");
                    setup.done(warden[1], player);
                })
                .thenSucceed();
    }

    /** The arena resets while it is stunned over the pit: the next fight starts on its feet, solid, in phase 1. */
    @GameTest(template = "gametest/empty", batch = "motion_veil_reset", timeoutTicks = 3000)
    public static void aResetDuringAStunLeavesNothingForTheNextFight(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil_reset", 5);
        ServerPlayer player = setup.player();
        player.setInvulnerable(true);
        TheVeilWarden[] warden = new TheVeilWarden[1];
        BlockPos strip = setup.site.world(0, -1, 5);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ticking(setup.level, setup.site), "the court ticks"))
                .thenExecute(() -> warden[0] = setup.wake())
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenExecute(() -> warden[0].setHealth(warden[0].getMaxHealth() * 0.25F))
                .thenWaitUntil(() -> helper.assertTrue(warden[0].phase() == 3 && !warden[0].isChangingPhase()
                        && setup.level.getBlockState(strip).isAir(), "phase 3, the strip fallen"))
                .thenExecute(() -> {
                    Vec3 over = setup.site.world(new Vec3(0.5, 0.0, 5.5));
                    warden[0].teleportTo(over.x, over.y, over.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(warden[0].isNoGravity(), "it holds over the pit"))
                .thenExecute(() -> warden[0].stun(200))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertTrue(warden[0].isStunned(), "stunned");
                    setup.arena.reset(setup.level);
                    // Asleep its fight tick no longer runs: only the reset itself can let go of the hold.
                    helper.assertFalse(warden[0].isNoGravity(), "asleep it stands on the floor");
                    Vec3 at = setup.site.world(new Vec3(-9.0, 0.0, 8.0));
                    player.teleportTo(at.x, at.y, at.z);
                })
                .thenWaitUntil(() -> helper.assertTrue(setup.arena.wake(setup.level, false), "wakes again"))
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenIdle(3)
                .thenExecute(() -> {
                    helper.assertValueEqual(warden[0].phase(), 1, "phase");
                    helper.assertTrue(warden[0].mayStrike(), "it may strike at once");
                    helper.assertFalse(warden[0].isVeiled(), "it is not in the mist");
                    helper.assertValueEqual(warden[0].action(), VeilAction.NONE, "what it shows");
                    setup.done(warden[0], player);
                })
                .thenSucceed();
    }

    /**
     * Review M1 #1 and #2: hovering over the pit it takes no step up, so with its prey across the plinth it gets off on
     * its own side, and it glides off at its walking pace (not the crawl of its air speed).
     */
    @GameTest(template = "gametest/empty", batch = "motion_veil_pit", timeoutTicks = 3000)
    public static void overThePitItGlidesOffOnItsOwnSide(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil_pit", 7);
        ServerPlayer player = setup.player();
        player.setInvulnerable(true);
        TheVeilWarden[] warden = new TheVeilWarden[1];
        BlockPos strip = setup.site.world(-3, -1, 0);
        // the most it moved in a tick over the pit
        double[] fastest = {0.0};
        long[] start = {-1L};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(ticking(setup.level, setup.site), "the court ticks"))
                .thenExecute(() -> warden[0] = setup.wake())
                .thenWaitUntil(() -> setup.awake(warden[0]))
                .thenExecute(() -> warden[0].setHealth(warden[0].getMaxHealth() * 0.25F))
                .thenWaitUntil(() -> helper.assertTrue(warden[0].phase() == 3 && warden[0].mayStrike()
                        && setup.level.getBlockState(strip).isAir(), "phase 3, the strip fallen"))
                .thenExecute(() -> {
                    // Beside the plinth over the pit, facing its prey across it.
                    Vec3 over = setup.site.world(new Vec3(-3.0, 0.0, 0.0));
                    warden[0].teleportTo(over.x, over.y, over.z);
                    Vec3 across = setup.site.world(new Vec3(12.0, 0.0, 0.0));
                    player.teleportTo(across.x, across.y, across.z);
                })
                .thenExecuteFor(20, () -> warden[0].turnToward(player.getX(), player.getZ(), 20.0F))
                .thenExecute(() -> {
                    helper.assertTrue(warden[0].isNoGravity(), "it holds over the pit");
                    helper.assertTrue(warden[0].gait().glide(), "it glides over the pit");
                    warden[0].setTarget(player);
                    warden[0].setNoAi(false);
                    start[0] = helper.getTick();
                })
                .thenWaitUntil(() -> {
                    TheVeilWarden veil = warden[0];
                    if (veil.isNoGravity()) {
                        fastest[0] = Math.max(fastest[0], Math.sqrt(Mth.lengthSquared(veil.getX() - veil.xo, veil.getZ() - veil.zo)));
                    }
                    Vec3 local = setup.site.local(veil.position());
                    helper.assertTrue(Math.abs(local.x) > VeilCloisterLayout.COLLAPSE_HALF_X + 0.5 && !veil.isNoGravity(),
                            "still over the pit: " + local);
                })
                .thenExecute(() -> {
                    Vec3 local = setup.site.local(warden[0].position());
                    long ticks = helper.getTick() - start[0];
                    helper.assertTrue(ticks <= 100, "off the pit only after " + ticks + " ticks");
                    helper.assertTrue(local.x < 0.0, "off on its own side, not across the plinth: " + local);
                    helper.assertTrue(fastest[0] > 0.2, "it glides at its walk, not its air speed: " + fastest[0]);
                    setup.done(warden[0], player);
                })
                .thenSucceed();
    }

    /**
     * The fight goal leaves the turning to the attack. The rear sweep does not track, so it must not turn at all. Vanilla
     * still ticks an every-tick goal on the odd tick after a blow started on a full tick (by {@code tickCount + id}),
     * which turned it before the guard. Its rear sweeps come in cycles of even length, so one tick at its side shifts
     * the next one; two sweeps of each parity are checked.
     */
    @GameTest(template = "gametest/empty", batch = "motion_veil_goal", timeoutTicks = 6000)
    public static void theFightGoalDoesNotTurnItDuringItsAttack(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "motion_veil_goal", 6);
        ServerPlayer player = setup.player();
        player.setInvulnerable(true);
        TheVeilWarden[] warden = new TheVeilWarden[1];
        int[] parities = {0, 0};
        int[] last = {-1};
        float[] yaw = {Float.NaN};
        // started, finished, shift the next sweep
        boolean[] state = {false, false, false};
        helper.onEachTick(() -> {
            if (warden[0] == null) {
                if (ticking(setup.level, setup.site)) {
                    warden[0] = setup.wake();
                    warden[0].setNoAi(false);
                }
                return;
            }
            TheVeilWarden veil = warden[0];
            if (state[1] || veil.state() != WardenState.ACTIVE) {
                return;
            }
            if (!state[0]) {
                if (veil.phase() < 2) {
                    veil.setHealth(veil.getMaxHealth() * 0.5F);
                    return;
                }
                if (!veil.mayStrike()) {
                    return;
                }
                state[0] = true;
            }
            var runner = veil.attackRunner();
            if (runner.isRunning() && runner.current() == VeilWardenMotion.REAR_SWEEP) {
                if (Float.isNaN(yaw[0])) {
                    last[0] = (veil.tickCount + veil.getId()) & 1;
                    parities[last[0]]++;
                    // Shift the next sweep by a tick when this parity is done and the other is not.
                    state[2] = parities[last[0]] >= 2 && parities[1 - last[0]] < 2;
                } else {
                    float turned = Math.abs(Mth.wrapDegrees(veil.getYRot() - yaw[0]));
                    helper.assertTrue(turned < 0.01F, "it turned " + turned + " on tick " + runner.ticks()
                            + " of a rear sweep (parity " + last[0] + ")");
                }
                yaw[0] = veil.getYRot();
                return;
            }
            yaw[0] = Float.NaN;
            if (parities[0] >= 2 && parities[1] >= 2) {
                state[1] = true;
                setup.done(veil, player);
                helper.succeed();
                return;
            }
            if (veil.isVeiled()) {
                return;
            }
            if (state[2]) {
                // One tick at its side (90 to 120 degrees off): its count of ticks behind holds, the sweep comes a tick later.
                state[2] = false;
                setup.around(veil, player, 105.0F, 5.0);
                return;
            }
            // Keep behind it, so it answers with the rear sweep.
            setup.around(veil, player, 180.0F, 5.0);
        });
    }

    private static float middle(VeilBlade blade) {
        return (blade.fromDeg() + blade.toDeg()) / 2.0F;
    }

    /** The real cloister, high over the test area, with its own arena and a ticking court. */
    private record Setup(GameTestHelper helper, ServerLevel level, WardenSite site, WardenArena arena) {
        /**
         * {@code storey}: the cloisters are wider than the grid the batches stand on, so each test builds its own higher
         * up; a fight left over from a failed test elsewhere then cannot throw its players out.
         */
        static Setup create(GameTestHelper helper, String name, int storey) {
            ServerLevel level = helper.getLevel();
            TempleDesign temple = WardenKind.VEIL.temple();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT + storey * STOREY, 1)),
                    Direction.SOUTH);
            temple.build(new TempleCanvas(level, site, temple.layout(), site.world(temple.layout().protect().get(0)),
                    level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
            WardenArena arena = WardenArenas.of(level).add(level, "gametest_" + name, WardenKind.VEIL, site);
            force(level, site, true);
            return new Setup(helper, level, site, arena);
        }

        TheVeilWarden wake() {
            helper.assertTrue(arena.wake(level, false), "wakes");
            TheVeilWarden warden = (TheVeilWarden) arena.warden(level);
            warden.setNoAi(true);
            return warden;
        }

        void awake(TheVeilWarden warden) {
            helper.assertTrue(warden.state() == WardenState.ACTIVE, "not awake: " + warden.state());
        }

        /** Off the plinth, beside the middle strip, where its floor is the court's. */
        void standClear(TheVeilWarden warden) {
            Vec3 at = site.world(new Vec3(-9.0, 0.0, 0.0));
            warden.teleportTo(at.x, at.y, at.z);
        }

        ServerPlayer player() {
            ServerPlayer player = GameTestPlayers.survival(helper);
            Vec3 at = site.world(new Vec3(-9.0, 0.0, 8.0));
            player.teleportTo(at.x, at.y, at.z);
            // A mock player is never ticked by a connection, so its spawn protection would never run out.
            for (int i = 0; i <= 60; i++) {
                player.tick();
            }
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            player.setHealth(400.0F);
            return player;
        }

        /** Puts {@code player} {@code distance} out at {@code angle} degrees from its facing (positive: its left). */
        void around(TheVeilWarden warden, ServerPlayer player, float angle, double distance) {
            float yaw = (warden.getYRot() - angle) * Mth.DEG_TO_RAD;
            player.teleportTo(warden.getX() - Mth.sin(yaw) * distance, warden.getY(),
                    warden.getZ() + Mth.cos(yaw) * distance);
        }

        void done(TheVeilWarden warden, ServerPlayer... players) {
            arena.reset(level);
            WardenArenas.of(level).remove(level, arena.id());
            warden.discard();
            for (ServerPlayer player : players) {
                GameTestPlayers.remove(helper, player);
            }
            // The cloister stands above the test grid, where the grid's clean-up does not reach: a later test there
            // would lose its sky.
            BoundingBox box = site.world(WardenKind.VEIL.temple().layout().bounds());
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            force(level, site, false);
        }
    }

    private static boolean ticking(ServerLevel level, WardenSite site) {
        for (int x = -VeilCloisterLayout.COURT; x <= VeilCloisterLayout.COURT; x += 8) {
            for (int z = -VeilCloisterLayout.COURT; z <= VeilCloisterLayout.COURT; z += 8) {
                if (!level.isPositionEntityTicking(site.world(x, 0, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void force(ServerLevel level, WardenSite site, boolean forced) {
        ChunkPos centre = new ChunkPos(site.origin());
        if (forced) {
            // Load the ring round them now: a chunk only ticks entities once its neighbours are there.
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    level.getChunk(centre.x + x, centre.z + z);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setChunkForced(centre.x + x, centre.z + z, forced);
            }
        }
    }

    private static boolean hit(ServerLevel level, ServerPlayer player, TheVeilWarden warden, WardenSite site,
                               double x, double z) {
        Vec3 at = site.world(new Vec3(x, 0.0, z));
        warden.setPos(at.x, at.y, at.z);
        warden.invulnerableTime = 0;
        return warden.hurt(level.damageSources().playerAttack(player), 4.0F);
    }
}
