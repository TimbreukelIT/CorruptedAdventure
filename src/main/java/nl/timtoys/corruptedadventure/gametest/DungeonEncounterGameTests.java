package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.encounter.EncounterSystem;
import nl.timtoys.corruptedadventure.dungeon.encounter.Rosters;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonContext;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystem;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonMob;
import nl.timtoys.corruptedadventure.entity.dungeon.Mistborn;
import nl.timtoys.corruptedadventure.entity.dungeon.SampleRoster;
import nl.timtoys.corruptedadventure.entity.dungeon.TelegraphedMeleeGoal;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.LanternBearerRoster;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.LanternFlashGoal;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.VeilBrotherRoster;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The dungeon encounters (D7) in a roofed stone hall of their own per test (13 x 13 inside, each test at its own height
 * so the tests of a batch never share a block or a line of sight): waves sized for the peak of players, the caps, the
 * reset (a cleared {@code once} encounter stays), stray mobs, the mistborn rule, the announced blow, the lantern flash,
 * the miniboss and its flag, goals after a reload, and the statue that wakes. The test system wraps the real one to see
 * its chunk tickets.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonEncounterGameTests {
    private static final String BATCH = "dungeon_d7";
    /** The hall inside: x and z -6..6, y 0..4. */
    private static final BoundingBox TRIGGER = new BoundingBox(-6, 0, -6, 6, 3, 6);
    /** Rigs per forced chunk (GameTests run on the server thread). */
    private static final Map<Long, Integer> FORCED = new HashMap<>();
    /** What the Peaceful test changed, for {@link #afterPeace} (also after a failure or a timeout). */
    @Nullable
    private static Difficulty difficultyBefore;
    @Nullable
    private static Runnable peaceDone;

    private DungeonEncounterGameTests() {
    }

    // ------------------------------------------------------------------------------------------------ waves and caps

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 700)
    public static void aWaveIsSizedForThePeakOfPlayersWhichNeverDrops(GameTestHelper helper) {
        EncounterSpec spec = spec("pack", List.of(new BlockPos(-4, 0, -4), new BlockPos(0, 0, -5), new BlockPos(4, 0, -4)),
                SampleRoster.ID, 2, null, false);
        Rig rig = Rig.create(helper, "peak", 20, List.of(spec));
        ServerPlayer first = rig.player(-2, 3, true);
        ServerPlayer second = rig.player(2, 3, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("pack"), 4, "3 points, 2 players: +30 % = 4"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.system().players("pack"), 2, "sized for two");
                    helper.assertValueEqual(rig.living("pack").size(), 4, "four stand");
                    helper.assertTrue(rig.spy.held("encounter.pack"), "its chunks are held while it runs");
                    helper.assertValueEqual(rig.dungeon().value(EncounterSystem.stateValue("pack")), 1.0F, "state value: running");
                    rig.outside(second);
                    rig.killAll("pack");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("pack"), 8, "the second wave"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.system().wave("pack"), 1, "wave two");
                    helper.assertValueEqual(rig.living("pack").size(), 4, "still sized for two: the peak does not drop");
                    rig.killAll("pack");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().state("pack"), 2, "cleared"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.dungeon().flag("encounter.pack.cleared"), "its flag is on");
                    helper.assertFalse(rig.dungeon().isPermanent("encounter.pack.cleared"), "until the reset (not once)");
                    helper.assertFalse(rig.spy.held("encounter.pack"), "the tickets go when it is cleared");
                    rig.done(first, second);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_caps", timeoutTicks = 900)
    public static void atMostFourFightAtOnceSoloAndARunStopsAtItsCap(GameTestHelper helper) {
        int maxPerRun = ServerConfig.DUNGEON_ENCOUNTERS.maxPerRun.get();
        ServerConfig.DUNGEON_ENCOUNTERS.maxPerRun.set(7);
        List<BlockPos> six = List.of(new BlockPos(-5, 0, -5), new BlockPos(-2, 0, -5), new BlockPos(2, 0, -5),
                new BlockPos(5, 0, -5), new BlockPos(-5, 0, -2), new BlockPos(5, 0, -2));
        Rig rig = Rig.create(helper, "caps", 20, List.of(spec("horde", six, VeilBrotherRoster.ID, 2, null, false)));
        ServerPlayer player = rig.player(0, 4, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("horde"), 4, "four of six at once"))
                .thenExecuteAfter(40, () -> {
                    helper.assertValueEqual(rig.system().spawned("horde"), 4, "no fifth while four fight");
                    List<Mob> living = rig.living("horde");
                    living.get(0).kill();
                    living.get(1).kill();
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("horde"), 6, "the rest of the wave as room frees"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.living("horde").size(), 4, "again four at once");
                    rig.killAll("horde");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("horde"), 7, "wave two: one, the run's cap"))
                .thenExecuteAfter(40, () -> {
                    helper.assertValueEqual(rig.system().spawned("horde"), 7, "never more than the cap");
                    rig.killAll("horde");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().state("horde"), 2, "cleared at the cap"))
                .thenExecute(() -> {
                    ServerConfig.DUNGEON_ENCOUNTERS.maxPerRun.set(maxPerRun);
                    rig.done(player);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ reset

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 600)
    public static void aResetTakesItsMobsAwayButAClearedOnceEncounterStays(GameTestHelper helper) {
        EncounterSpec pack = spec("pack", List.of(new BlockPos(-4, 0, -4), new BlockPos(4, 0, -4)), SampleRoster.ID, 1, null, false);
        EncounterSpec keeper = spec("keeper", List.of(new BlockPos(0, 0, -5)), SampleRoster.ID, 1, "miniboss.keeper.dead", true);
        Rig rig = Rig.create(helper, "reset", 40, List.of(pack, keeper));
        ServerPlayer player = rig.player(0, 4, true);
        Mob[] stray = new Mob[1];
        helper.startSequence()
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(rig.system().spawned("pack"), 2, "the pack stands");
                    helper.assertValueEqual(rig.system().spawned("keeper"), 1, "the keeper stands");
                })
                .thenExecute(() -> rig.killAll("keeper"))
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().state("keeper"), 2, "the keeper is cleared"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.dungeon().isPermanent("miniboss.keeper.dead"), "its own flag, for good (once)");
                    helper.assertTrue(rig.dungeon().isPermanent("encounter.keeper.cleared"), "and its cleared flag");
                    // A mob of this dungeon no run knows: left over from a reset while its chunk was unloaded.
                    stray[0] = rig.markedZombie("pack", 0, 0);
                })
                .thenWaitUntil(() -> helper.assertTrue(stray[0].isRemoved(), "a stray is removed"))
                .thenExecute(() -> {
                    List<Mob> mobs = rig.living("pack");
                    helper.assertValueEqual(mobs.size(), 2, "the pack is still there");
                    rig.outside(player);
                    rig.dungeon().resetSection("hall");
                    helper.assertTrue(mobs.stream().allMatch(Entity::isRemoved), "its mobs are gone");
                    helper.assertValueEqual(rig.system().state("pack"), 0, "idle again");
                    helper.assertTrue(rig.system().mobs("pack").isEmpty(), "nothing counted");
                    helper.assertValueEqual(rig.dungeon().value(EncounterSystem.stateValue("pack")), 0.0F, "state value: idle");
                    helper.assertValueEqual(rig.system().state("keeper"), 2, "the once encounter stays cleared");
                    helper.assertTrue(rig.dungeon().isPermanent("miniboss.keeper.dead"), "its flag stays");
                    helper.assertFalse(rig.spy.held("encounter.pack"), "no tickets after the reset");
                    rig.inside(player, 0, 4);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("pack"), 2, "the pack comes again"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.system().state("keeper"), 2, "the keeper does not");
                    helper.assertTrue(rig.system().mobs("keeper").isEmpty(), "nothing of him stands");
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_reset", timeoutTicks = 600)
    public static void theEmptyDungeonPutsItsEncounterBackNeverWithAPlayerInside(GameTestHelper helper) {
        int seconds = ServerConfig.DUNGEONS.emptyResetSeconds.get();
        ServerConfig.DUNGEONS.emptyResetSeconds.set(1);
        EncounterSpec spec = spec("watch", List.of(new BlockPos(0, 0, -5)), SampleRoster.ID, 1, null, false);
        Rig rig = Rig.create(helper, "empty", 20, List.of(spec));
        ServerPlayer player = rig.player(0, 4, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(rig.living("watch").size(), 1, "it stands"))
                .thenExecuteAfter(80, () -> {
                    helper.assertValueEqual(rig.living("watch").size(), 1, "no reset with a player inside");
                    rig.outside(player);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().state("watch"), 0, "empty long enough: idle again"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.system().mobs("watch").isEmpty(), "its mob is gone");
                    ServerConfig.DUNGEONS.emptyResetSeconds.set(seconds);
                    rig.done(player);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ mistborn

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 400)
    public static void aMistbornBrotherIsMistOutsideTheLightAndSolidInIt(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "mist", 60, List.of());
        Mob brother = rig.rosterMob(VeilBrotherRoster.ID, 0, 0);
        // It stands where it is (no knockback either: a blow would throw it into the far lamp's circle); the light
        // round it is what the test moves.
        brother.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        brother.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
        ArmorStand attacker = new ArmorStand(rig.level, 0, 0, 0);
        Vec3 corner = Vec3.atBottomCenterOf(rig.world(-5, 0, 5));
        attacker.moveTo(corner.x, corner.y, corner.z);
        rig.level.addFreshEntity(attacker);
        float full = brother.getHealth();
        helper.startSequence()
                .thenExecute(() -> {
                    rig.lamp(3, 0, 0, VeilLampBlock.Phase.OFF);
                    rig.lamp(6, 0, 0, VeilLampBlock.Phase.LIT);
                })
                .thenWaitUntil(() -> helper.assertTrue(brother.hasEffect(MobEffects.INVISIBILITY), "mist: invisible"))
                .thenExecute(() -> {
                    helper.assertFalse(Mistborn.inLight(rig.level, brother.position()), "a lit lamp 6 away is too far");
                    helper.assertFalse(brother.hurt(rig.level.damageSources().mobAttack(attacker), 4.0F), "the blow goes through");
                    helper.assertValueEqual(brother.getHealth(), full, "untouched");
                    rig.lamp(3, 0, 0, VeilLampBlock.Phase.LIT);
                })
                .thenWaitUntil(() -> helper.assertFalse(brother.hasEffect(MobEffects.INVISIBILITY), "in the circle: visible"))
                .thenExecute(() -> {
                    helper.assertTrue(brother.hurt(rig.level.damageSources().mobAttack(attacker), 4.0F), "solid: it is hit");
                    helper.assertTrue(brother.getHealth() < full, "hurt");
                    rig.lamp(3, 0, 0, VeilLampBlock.Phase.OFF);
                })
                .thenWaitUntil(() -> helper.assertTrue(brother.hasEffect(MobEffects.INVISIBILITY), "the lamp out: mist again"))
                .thenExecute(() -> rig.lamp(3, 0, 0, VeilLampBlock.Phase.FIXED))
                .thenWaitUntil(() -> helper.assertFalse(brother.hasEffect(MobEffects.INVISIBILITY), "a fixed lamp holds it too"))
                .thenExecuteAfter(12, () -> {
                    float before = brother.getHealth();
                    helper.assertTrue(brother.hurt(rig.level.damageSources().mobAttack(attacker), 2.0F), "hit by the fixed light");
                    helper.assertTrue(brother.getHealth() < before, "hurt again");
                    attacker.discard();
                    rig.done();
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ attacks

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void theBlowLandsTheWindupAfterTheGlowStarts(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "blow", 80, List.of());
        ServerPlayer player = rig.player(0, 2, false);
        Mob zombie = rig.rosterMob(SampleRoster.ID, 0, 0);
        zombie.setTarget(player);
        TelegraphedMeleeGoal goal = goal(zombie, TelegraphedMeleeGoal.class);
        long[] glow = {-1L};
        int windup = ServerConfig.DUNGEON_ENCOUNTERS.brotherWindupTicks.get();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    glow[0] = goal.windupStartedAt();
                    helper.assertTrue(glow[0] >= 0L, "the hood glows");
                })
                .thenExecute(() -> helper.assertValueEqual(player.getHealth(), player.getMaxHealth(), "nothing yet"))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < player.getMaxHealth(), "the blow lands"))
                .thenExecute(() -> {
                    long after = rig.level.getGameTime() - glow[0];
                    helper.assertTrue(after >= windup && after <= windup + 1, "the blow " + after + " ticks after the glow");
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void theFlashBlindsWhoSeesTheLanternNotWhoStandsBehindAPillar(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "flash", 100, List.of());
        // A wall between the lantern and the second player.
        rig.fill(1, 0, -1, 3, 4, -1, Blocks.STONE.defaultBlockState());
        ServerPlayer open = rig.player(0, 2, false);
        ServerPlayer covered = rig.player(4, 2, false);
        Mob bearer = rig.rosterMob(LanternBearerRoster.ID, 0, -4);
        bearer.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        bearer.setTarget(open);
        LanternFlashGoal goal = goal(bearer, LanternFlashGoal.class);
        long[] raised = {-1L};
        int windup = ServerConfig.DUNGEON_ENCOUNTERS.flashWindupTicks.get();
        helper.startSequence()
                .thenWaitUntil(() -> {
                    raised[0] = goal.raisedAt();
                    helper.assertTrue(raised[0] >= 0L, "the lantern is raised");
                })
                .thenWaitUntil(() -> helper.assertTrue(open.hasEffect(MobEffects.BLINDNESS), "it flashes"))
                .thenExecute(() -> {
                    long after = rig.level.getGameTime() - raised[0];
                    helper.assertTrue(after >= windup && after <= windup + 1, "the flash " + after + " ticks after the raise");
                    helper.assertFalse(covered.hasEffect(MobEffects.BLINDNESS), "behind the pillar the light does not reach");
                    rig.done(open, covered);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ miniboss

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 400)
    public static void theMinibossBarAndDeathSetItsFlagForGoodAndLetTheChunksGo(GameTestHelper helper) {
        EncounterSpec spec = spec("chapter", List.of(new BlockPos(0, 0, -4)), LanternBearerRoster.ID, 1,
                "miniboss.lanternbearer.dead", true);
        Rig rig = Rig.create(helper, "miniboss", 120, List.of(spec));
        ServerPlayer player = rig.player(0, 4, true);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("chapter"), 1, "he stands"))
                .thenWaitUntil(() -> helper.assertTrue(rig.system().barPlayers("chapter").contains(player), "his bar shows"))
                .thenExecute(() -> {
                    // A reload closes the old instance: its bar goes; the same system makes it anew.
                    Dungeons.of(rig.level).reload(rig.id);
                    helper.assertTrue(rig.system().barPlayers("chapter").isEmpty(), "closed with the dungeon");
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.system().barPlayers("chapter").contains(player), "his bar again"))
                // Lost his target (as when vanilla lets an unseen player go): the fight gives it back.
                .thenExecute(() -> rig.bearer("chapter").setTarget(null))
                .thenWaitUntil(() -> helper.assertTrue(rig.bearer("chapter").getTarget() == player, "his target again"))
                .thenExecute(() -> {
                    Mob bearer = rig.bearer("chapter");
                    helper.assertValueEqual((double) bearer.getMaxHealth(), ServerConfig.DUNGEON_ENCOUNTERS.bearerHealth.get(),
                            "solo health");
                    helper.assertTrue(rig.spy.held("encounter.chapter"), "chunks held");
                    bearer.kill();
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().state("chapter"), 2, "cleared"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.dungeon().isPermanent("miniboss.lanternbearer.dead"), "his flag, for good");
                    helper.assertFalse(rig.spy.held("encounter.chapter"), "the chunks go");
                    helper.assertTrue(rig.system().barPlayers("chapter").isEmpty(), "the bar is gone");
                    rig.dungeon().resetAll();
                    helper.assertValueEqual(rig.system().state("chapter"), 2, "once per world: not back after a reset");
                    // NBT round trip of the system.
                    CompoundTag saved = rig.system().save();
                    EncounterSystem copy = new EncounterSystem();
                    copy.load(saved);
                    helper.assertValueEqual(copy.state("chapter"), 2, "state saved");
                    // His brothers count too, if a flash came before the blow (the player here is safe, not unseen).
                    helper.assertValueEqual(copy.spawned("chapter"), rig.system().spawned("chapter"), "count saved");
                    rig.done(player);
                })
                .thenSucceed();
    }

    /**
     * Decision D8: on Peaceful vanilla takes the miniboss away at once, but that never counts as beaten. His fight goes
     * back to waiting, no flag comes on (the mist gate stays shut), and once the difficulty is higher he stands again.
     * Own batch: it changes the server's difficulty.
     */
    @GameTest(template = "gametest/empty", batch = BATCH + "_peaceful", timeoutTicks = 600)
    public static void onPeacefulTheMinibossWaitsAndIsNeverLost(GameTestHelper helper) {
        EncounterSpec spec = spec("chapter", List.of(new BlockPos(0, 0, -4)), LanternBearerRoster.ID, 1,
                "miniboss.lanternbearer.dead", true);
        Rig rig = Rig.create(helper, "peaceful", 160, List.of(spec));
        ServerPlayer player = rig.player(0, 4, true);
        difficultyBefore = rig.level.getDifficulty();
        peaceDone = () -> rig.done(player);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.bearer("chapter").isAlive(), "he stands"))
                .thenExecute(() -> difficulty(rig.level, Difficulty.PEACEFUL))
                // Long past the misses after which a mob that is gone counts as dead; the player stays in the trigger.
                .thenExecuteAfter(100, () -> {
                    helper.assertValueEqual(rig.system().state("chapter"), 0, "waiting, not cleared");
                    helper.assertFalse(rig.dungeon().flag("miniboss.lanternbearer.dead"), "no flag: the gate stays shut");
                    helper.assertFalse(rig.dungeon().flag(EncounterSystem.clearedFlag("chapter")), "not cleared");
                    helper.assertTrue(rig.system().mobs("chapter").isEmpty(), "nothing of him counted");
                    helper.assertFalse(rig.spy.held("encounter.chapter"), "no tickets while he waits");
                    helper.assertTrue(rig.system().barPlayers("chapter").isEmpty(), "no bar");
                    difficulty(rig.level, Difficulty.NORMAL);
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.bearer("chapter").isAlive(), "he stands again"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.system().state("chapter"), 1, "his fight runs");
                    helper.assertFalse(rig.dungeon().flag("miniboss.lanternbearer.dead"), "still no flag");
                    rig.done(player);
                    peaceDone = null;
                })
                .thenSucceed();
    }

    /** The difficulty back and the rig gone however the Peaceful test ended, or later batches would run on Peaceful. */
    @AfterBatch(batch = BATCH + "_peaceful")
    public static void afterPeace(ServerLevel level) {
        if (difficultyBefore != null) {
            difficulty(level, difficultyBefore);
            difficultyBefore = null;
        }
        if (peaceDone != null) {
            peaceDone.run();
            peaceDone = null;
        }
    }

    private static void difficulty(ServerLevel level, Difficulty difficulty) {
        level.getServer().setDifficulty(difficulty, true);
    }

    // ------------------------------------------------------------------------------------------------ reload, statue

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 800)
    public static void theFlashCallsInBrothersWhoGoWithAResetAndFadeWhenHeFalls(GameTestHelper helper) {
        EncounterSpec spec = spec("chapter", List.of(new BlockPos(0, 0, -4)), LanternBearerRoster.ID, 1,
                "miniboss.lanternbearer.dead", true);
        Rig rig = Rig.create(helper, "summon", 180, List.of(spec));
        // Safe: the brothers' blows do not matter here; the flash still blinds.
        ServerPlayer player = rig.player(0, 4, true);
        List<Mob> called = new ArrayList<>();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "the flash"))
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().mobs("chapter").size(), 3, "two brothers called in"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.system().spawned("chapter"), 3, "they count for the run's cap");
                    for (Mob mob : rig.living("chapter")) {
                        if (mob instanceof Zombie) {
                            helper.assertValueEqual(DungeonMob.mark(mob).roster(), VeilBrotherRoster.ID, "a brother");
                            called.add(mob);
                        }
                    }
                    helper.assertValueEqual(called.size(), 2, "two zombies");
                    // Hurt a brother (no attacker: the mist does not hold it off); the bar must stay on him.
                    called.get(0).hurt(rig.level.damageSources().generic(), 4.0F);
                    helper.assertTrue(called.get(0).getHealth() < called.get(0).getMaxHealth(), "the brother is hurt");
                })
                .thenExecuteAfter(6, () -> {
                    helper.assertTrue(rig.system().barPlayers("chapter").contains(player), "the bar shows");
                    helper.assertValueEqual(rig.system().barProgress("chapter"), 1.0F, "the bar is his, not a brother's");
                    // A reset takes them with him (he has not fallen yet, so he comes again).
                    player.removeEffect(MobEffects.BLINDNESS);
                    rig.outside(player);
                    rig.dungeon().resetSection("hall");
                    helper.assertTrue(called.stream().allMatch(Entity::isRemoved), "the brothers go with the reset");
                    helper.assertTrue(rig.system().mobs("chapter").isEmpty(), "nothing counted");
                    called.clear();
                    rig.inside(player, 0, 4);
                })
                .thenWaitUntil(() -> helper.assertTrue(player.hasEffect(MobEffects.BLINDNESS), "he flashes again"))
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().mobs("chapter").size(), 3, "and calls them again"))
                .thenExecute(() -> {
                    for (Mob mob : rig.living("chapter")) {
                        if (mob instanceof Zombie) {
                            called.add(mob);
                        } else {
                            mob.kill();
                        }
                    }
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().state("chapter"), 2, "he fell: cleared"))
                .thenExecute(() -> {
                    helper.assertTrue(called.stream().allMatch(Entity::isRemoved), "his brothers faded with him");
                    helper.assertTrue(rig.dungeon().isPermanent("miniboss.lanternbearer.dead"), "his flag, for good");
                    player.removeEffect(MobEffects.BLINDNESS);
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 400)
    public static void aReloadedBrotherGetsItsGoalsBackAndStaysItsEncounters(GameTestHelper helper) {
        EncounterSpec spec = spec("pair", List.of(new BlockPos(-3, 0, -4), new BlockPos(3, 0, -4)), VeilBrotherRoster.ID, 1,
                null, false);
        Rig rig = Rig.create(helper, "reload", 140, List.of(spec));
        ServerPlayer player = rig.player(0, 4, true);
        Mob[] loaded = new Mob[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().spawned("pair"), 2, "two brothers"))
                .thenExecute(() -> {
                    Mob brother = rig.living("pair").get(0);
                    UUID uuid = brother.getUUID();
                    CompoundTag tag = new CompoundTag();
                    helper.assertTrue(brother.save(tag), "saved");
                    // As if its chunk was unloaded and loaded again: a new entity from the saved data.
                    brother.discard();
                    Entity entity = EntityType.loadEntityRecursive(tag, rig.level, e -> e);
                    helper.assertTrue(entity instanceof Mob mob && mob.getUUID().equals(uuid), "the same brother");
                    loaded[0] = (Mob) entity;
                    rig.level.addFreshEntity(loaded[0]);
                    helper.assertTrue(goal(loaded[0], TelegraphedMeleeGoal.class) != null, "its blow is back");
                    helper.assertTrue(goal(loaded[0], Mistborn.RefreshGoal.class) != null, "and its mist");
                })
                .thenExecuteAfter(50, () -> {
                    helper.assertFalse(loaded[0].isRemoved(), "not taken for a stray");
                    helper.assertTrue(rig.system().mobs("pair").contains(loaded[0].getUUID()), "still the encounter's");
                    helper.assertValueEqual(rig.system().spawned("pair"), 2, "nothing new stood up");
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 400)
    public static void aStatueStandsStillUntilTheEncounterStartsThenWakes(GameTestHelper helper) {
        EncounterSpec spec = spec("tower", List.of(new BlockPos(0, 0, -5)), VeilBrotherRoster.STATUE_ID, 1, null, false);
        Rig rig = Rig.create(helper, "statue", 160, List.of(spec));
        ServerPlayer player = rig.player(0, 0, true);
        rig.outside(player);
        Mob[] statue = new Mob[1];
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(rig.system().mobs("tower").size(), 1, "a statue in its niche"))
                .thenExecuteAfter(25, () -> {
                    statue[0] = (Mob) rig.level.getEntity(rig.system().mobs("tower").iterator().next());
                    helper.assertTrue(statue[0] != null && statue[0].isNoAi() && statue[0].isInvulnerable(), "still and unharmed");
                    helper.assertFalse(statue[0].hasEffect(MobEffects.INVISIBILITY), "a statue, not mist");
                    helper.assertValueEqual(rig.system().state("tower"), 0, "the encounter waits");
                    rig.inside(player, 0, 4);
                })
                .thenWaitUntil(() -> helper.assertFalse(statue[0].isNoAi(), "it wakes"))
                .thenExecute(() -> {
                    helper.assertFalse(statue[0].isInvulnerable(), "and can be hurt");
                    helper.assertValueEqual(rig.system().spawned("tower"), 1, "it is the wave: nothing else stood up");
                })
                .thenWaitUntil(() -> helper.assertTrue(statue[0].hasEffect(MobEffects.INVISIBILITY), "awake it is mist"))
                .thenExecute(() -> rig.done(player))
                .thenSucceed();
    }

    // ------------------------------------------------------------------------------------------------ rig

    private static EncounterSpec spec(String id, List<BlockPos> spawns, String roster, int waves, @Nullable String flag,
                                      boolean once) {
        return new EncounterSpec(id, "hall", TRIGGER, spawns, roster, waves, flag, once);
    }

    @Nullable
    private static <T extends Goal> T goal(Mob mob, Class<T> type) {
        for (WrappedGoal wrapped : mob.goalSelector.getAvailableGoals()) {
            if (type.isInstance(wrapped.getGoal())) {
                return type.cast(wrapped.getGoal());
            }
        }
        return null;
    }

    private record Rig(GameTestHelper helper, ServerLevel level, String id, WardenSite site, DungeonPlan plan, Spy spy) {
        /** A stone hall 13 x 13 inside (floor y -1, walls, roof y 5), a ledge outside at z 12..16 to stand near. */
        static Rig create(GameTestHelper helper, String name, int height, List<EncounterSpec> encounters) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, height, 1)), Direction.SOUTH);
            Rig rig = new Rig(helper, level, "gametest_d7_" + name, site, plan(site, encounters), new Spy());
            rig.fill(-8, -2, -8, 8, 6, 8, Blocks.AIR.defaultBlockState());
            rig.fill(-7, -1, -7, 7, 5, 7, Blocks.STONE.defaultBlockState());
            rig.fill(-6, 0, -6, 6, 4, 6, Blocks.AIR.defaultBlockState());
            rig.fill(-1, -1, 12, 3, -1, 16, Blocks.STONE.defaultBlockState());
            Dungeons.of(level).add(rig.id, rig.plan, null, List.of(rig.spy));
            force(level, site, true);
            return rig;
        }

        static DungeonPlan plan(WardenSite site, List<EncounterSpec> encounters) {
            BoundingBox bounds = new BoundingBox(-8, -2, -8, 8, 6, 8);
            SectionSpec hall = new SectionSpec("hall", List.of(new BoundingBox(-7, -1, -7, 7, 5, 7)), List.of());
            return new DungeonPlan(1, WardenKind.VEIL, site, bounds, List.of(), List.of(hall), List.of(), encounters,
                    List.of(), List.of(), List.of(bounds), List.of(), Map.of());
        }

        /**
         * The halls of a batch stand above each other in the same chunks: a chunk is let go only when the last rig on
         * it is done, or a test that ends first would stop its neighbours' mobs from ticking.
         */
        static void force(ServerLevel level, WardenSite site, boolean forced) {
            ChunkPos middle = new ChunkPos(site.origin());
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    long chunk = ChunkPos.asLong(middle.x + x, middle.z + z);
                    int users = FORCED.merge(chunk, forced ? 1 : -1, Integer::sum);
                    if (users <= 0) {
                        FORCED.remove(chunk);
                    }
                    if (forced ? users == 1 : users <= 0) {
                        level.setChunkForced(middle.x + x, middle.z + z, forced);
                    }
                }
            }
        }

        void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            BoundingBox box = site.world(new BoundingBox(x0, y0, z0, x1, y1, z1));
            BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                    .forEach(pos -> level.setBlock(pos, state, 2));
        }

        BlockPos world(int x, int y, int z) {
            return site.world(x, y, z);
        }

        DungeonInstance dungeon() {
            return Dungeons.of(level).find(id);
        }

        EncounterSystem system() {
            return spy.inner;
        }

        void lamp(int x, int y, int z, VeilLampBlock.Phase phase) {
            level.setBlockAndUpdate(world(x, y, z), ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState()
                    .setValue(VeilLampBlock.PHASE, phase));
        }

        /** A survival player in the hall; {@code safe} = no harm comes to them (and mobs do not pick them themselves). */
        ServerPlayer player(int x, int z, boolean safe) {
            ServerPlayer player = GameTestPlayers.survival(helper);
            if (safe) {
                player.getAbilities().invulnerable = true;
            } else {
                // A mock player is never ticked by a connection, so its spawn protection would never run out.
                for (int i = 0; i <= 60; i++) {
                    player.tick();
                }
            }
            inside(player, x, z);
            return player;
        }

        void inside(ServerPlayer player, int x, int z) {
            Vec3 at = Vec3.atBottomCenterOf(world(x, 0, z));
            player.teleportTo(at.x, at.y, at.z);
            player.setDeltaMovement(Vec3.ZERO);
            player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,
                    Vec3.atCenterOf(world(0, 1, -5)));
        }

        /** On the ledge outside the hall: out of the section, still near the dungeon. */
        void outside(ServerPlayer player) {
            Vec3 at = Vec3.atBottomCenterOf(world(1, 0, 14));
            player.teleportTo(at.x, at.y, at.z);
            player.setDeltaMovement(Vec3.ZERO);
        }

        /** The Lanternbearer himself: after a flash his summoned brothers live in the same run, in no fixed order. */
        Mob bearer(String encounter) {
            return living(encounter).stream().filter(mob -> mob.getType() == EntityType.WITHER_SKELETON).findFirst()
                    .orElseThrow(() -> new GameTestAssertException("no Lanternbearer in " + encounter));
        }

        List<Mob> living(String encounter) {
            List<Mob> mobs = new ArrayList<>();
            for (UUID uuid : system().mobs(encounter)) {
                if (level.getEntity(uuid) instanceof Mob mob && mob.isAlive()) {
                    mobs.add(mob);
                }
            }
            return mobs;
        }

        void killAll(String encounter) {
            living(encounter).forEach(Mob::kill);
        }

        /** A mob of a roster with this dungeon's mark (no encounter knows it), with its goals. */
        Mob rosterMob(String roster, int x, int z) {
            Vec3 at = Vec3.atBottomCenterOf(world(x, 0, z));
            Mob mob = Rosters.of(roster).orElseThrow().create(level, at, 0.0F, 0, 1);
            DungeonMob.mark(mob, new DungeonMob.Mark("gametest", "none", roster));
            level.addFreshEntity(mob);
            return mob;
        }

        /** A zombie marked as one of this dungeon's encounter mobs, unknown to its run. */
        Mob markedZombie(String encounter, int x, int z) {
            Zombie zombie = EntityType.ZOMBIE.create(level);
            Vec3 at = Vec3.atBottomCenterOf(world(x, 0, z));
            zombie.moveTo(at.x, at.y, at.z);
            DungeonMob.mark(zombie, new DungeonMob.Mark(EncounterSystem.key(plan), encounter, SampleRoster.ID));
            level.addFreshEntity(zombie);
            return zombie;
        }

        void done(ServerPlayer... players) {
            for (EncounterSpec spec : plan.encounters()) {
                for (UUID uuid : system().mobs(spec.id())) {
                    Entity entity = level.getEntity(uuid);
                    if (entity != null) {
                        entity.discard();
                    }
                }
            }
            level.getEntitiesOfClass(Mob.class, net.minecraft.world.phys.AABB.of(site.world(plan.bounds())),
                    DungeonMob::is).forEach(Entity::discard);
            Dungeons.of(level).remove(id);
            force(level, site, false);
            for (ServerPlayer player : players) {
                GameTestPlayers.remove(helper, player);
            }
        }
    }

    /** The real encounter system, seen through a context that remembers its chunk tickets. */
    private static final class Spy implements DungeonSystem {
        final EncounterSystem inner = new EncounterSystem();
        final Map<String, Boolean> held = new HashMap<>();

        boolean held(String owner) {
            return held.getOrDefault(owner, false);
        }

        private DungeonContext watch(DungeonContext c) {
            return new DungeonContext() {
                @Override
                public ServerLevel level() {
                    return c.level();
                }

                @Override
                public DungeonPlan plan() {
                    return c.plan();
                }

                @Override
                public boolean flag(String flag) {
                    return c.flag(flag);
                }

                @Override
                public void setFlag(String flag, boolean on, boolean permanent) {
                    c.setFlag(flag, on, permanent);
                }

                @Override
                public float value(String key) {
                    return c.value(key);
                }

                @Override
                public void setValue(String key, float v) {
                    c.setValue(key, v);
                }

                @Override
                public List<ServerPlayer> playersIn(String section) {
                    return c.playersIn(section);
                }

                @Override
                public int peakPlayers(String section) {
                    return c.peakPlayers(section);
                }

                @Override
                public void holdChunks(String owner, boolean hold) {
                    held.put(owner, hold);
                    c.holdChunks(owner, hold);
                }

                @Override
                public void markDirty() {
                    c.markDirty();
                }
            };
        }

        @Override
        public void close() {
            inner.close();
        }

        @Override
        public String id() {
            return inner.id();
        }

        @Override
        public void tick(DungeonContext c) {
            inner.tick(watch(c));
        }

        @Override
        public void onFlag(DungeonContext c, String flag, boolean on) {
            inner.onFlag(watch(c), flag, on);
        }

        @Override
        public void reset(DungeonContext c, String section) {
            inner.reset(watch(c), section);
        }

        @Override
        public CompoundTag save() {
            return inner.save();
        }

        @Override
        public void load(CompoundTag tag) {
            inner.load(tag);
        }
    }
}
