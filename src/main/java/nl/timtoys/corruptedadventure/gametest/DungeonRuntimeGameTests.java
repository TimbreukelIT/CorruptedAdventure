package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.dungeon.protect.LightPlacing;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonCheckpoint;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonContext;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystem;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.Hearths;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanisms;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * The dungeon runtime (D4) with hand-made plans: flags and mechanisms, the reset (never with a player inside), the
 * crumbling floor, the protection and the teleport ban, the seal hearth (respawn with the bed kept, the catch) and the
 * arena link. Each test builds a 9 x 9 stone hall of its own at its own height above the test area, so the tests of a
 * batch never share a block; the reset and the arena have batches of their own (a short reset time in the config, the
 * arena's size).
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonRuntimeGameTests {
    private static final String BATCH = "dungeon_d4";

    private DungeonRuntimeGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void flagsDriveTheGateTheSameEveryTimeAndPermanentFlagsSurviveAReload(GameTestHelper helper) {
        MechanismSpec gate = gate("gate", List.of("lever.pull"), false);
        Rig rig = Rig.create(helper, "flags", 20, plan -> plan.mechanisms.add(gate));
        ServerPlayer player = rig.player(0, 0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.state(0, 0, 4).is(Blocks.IRON_BARS), "the gate is applied closed"))
                .thenExecute(() -> {
                    rig.dungeon().setFlag("lever.pull", true, true);
                    helper.assertTrue(rig.state(0, 1, 4).isAir(), "the flag opens it");
                    List<BlockState> once = rig.states(gate);
                    Mechanisms.of("swap").orElseThrow().apply(rig.level, rig.plan, gate, true, false);
                    helper.assertValueEqual(rig.states(gate), once, "applied twice = the same");
                    rig.dungeon().setFlag("zone.hall", true, false);
                    DungeonInstance reloaded = Dungeons.of(rig.level).reload(rig.id);
                    helper.assertTrue(reloaded != null && reloaded.isPermanent("lever.pull"), "permanent flag kept");
                    helper.assertTrue(reloaded.flag("zone.hall") && !reloaded.isPermanent("zone.hall"),
                            "transient flag kept until the reset");
                    // As if the blocks had not been saved: the reloaded dungeon applies everything again.
                    rig.level.setBlockAndUpdate(rig.world(0, 1, 4), Blocks.IRON_BARS.defaultBlockState());
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.state(0, 1, 4).isAir(), "applied again after the reload"))
                .thenExecute(() -> rig.done(player))
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_reset", timeoutTicks = 600)
    public static void aSectionIsPutBackOnlyOnceTheDungeonIsEmpty(GameTestHelper helper) {
        int seconds = ServerConfig.DUNGEONS.emptyResetSeconds.get();
        ServerConfig.DUNGEONS.emptyResetSeconds.set(1);
        Rig rig = Rig.create(helper, "reset", 20, plan -> {
            plan.mechanisms.add(gate("gate", List.of("zone.hall"), false));
            plan.mechanisms.add(new MechanismSpec("hall", "zone", "hall", new BoundingBox(-2, 0, -2, 2, 2, 2),
                    Direction.SOUTH, List.of(), false, Map.of()));
        });
        BlockPos trap = rig.world(2, -1, -2);
        ServerPlayer player = rig.player(0, 0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.dungeon().flag("zone.hall"), "the zone flags the first one in"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.state(0, 1, 4).isAir(), "its gate opens");
                    rig.dungeon().setFlag("lever.shortcut", true, true);
                    rig.level.setBlockAndUpdate(trap, Blocks.AIR.defaultBlockState());
                })
                .thenExecuteAfter(80, () -> {
                    helper.assertTrue(rig.dungeon().flag("zone.hall"), "no reset with a player inside");
                    helper.assertTrue(rig.level.getBlockState(trap).isAir(), "nothing put back yet");
                    // Out, but still near: the dungeon is empty and awake.
                    rig.move(player, 0, 14);
                })
                .thenWaitUntil(() -> helper.assertFalse(rig.dungeon().flag("zone.hall"), "the transient flag falls back"))
                .thenWaitUntil(() -> helper.assertTrue(rig.level.getBlockState(trap).is(Blocks.STONE), "the section is back"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.state(0, 1, 4).is(Blocks.IRON_BARS), "its gate closed again");
                    helper.assertTrue(rig.dungeon().isPermanent("lever.shortcut"), "the shortcut stays");
                    ServerConfig.DUNGEONS.emptyResetSeconds.set(seconds);
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void aCrumblingFloorWarnsFallsAndIsBackAfterTheReset(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "crumble", 40, plan -> plan.mechanisms.add(new MechanismSpec("floor", "crumble", "hall",
                new BoundingBox(-1, -1, 1, 1, -1, 3), Direction.SOUTH, List.of(), false, Map.of())));
        BlockPos floor = rig.world(0, -1, 2);
        ServerPlayer player = rig.player(0, 2);
        int delay = ServerConfig.DUNGEONS.crumbleDelayTicks.get();
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.dungeon().isActive(), "awake"))
                .thenExecuteAfter(Math.max(1, delay - 15), () -> {
                    helper.assertTrue(rig.level.getBlockState(floor).is(Blocks.STONE), "still standing during the warning");
                    helper.assertFalse(rig.dungeon().flag("crumble.floor"), "not yet");
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.level.getBlockState(floor).isAir(), "it falls"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.dungeon().flag("crumble.floor"), "flagged");
                    rig.move(player, 0, -2);
                    rig.dungeon().resetSection("hall");
                })
                // The player is in the section, so the restore finishes at once.
                .thenWaitUntil(() -> helper.assertTrue(rig.level.getBlockState(floor).is(Blocks.STONE), "back after the reset"))
                .thenExecute(() -> {
                    helper.assertFalse(rig.dungeon().flag("crumble.floor"), "the trap is armed again");
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 200)
    public static void theEngineWritesThroughTheProtectionPlayersAndPearlsDoNot(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "protect", 60, plan -> plan.mechanisms.add(gate("gate", List.of("open"), false)));
        ServerPlayer player = rig.player(0, 0);
        BlockPos wall = rig.world(-5, 0, 0);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.state(0, 0, 4).is(Blocks.IRON_BARS), "gate applied"))
                .thenExecute(() -> {
                    player.gameMode.destroyBlock(wall);
                    helper.assertTrue(rig.level.getBlockState(wall).is(Blocks.STONE), "survival breaks nothing");
                    BlockPos floor = rig.world(1, -1, 1);
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 4));
                    player.gameMode.useItemOn(player, rig.level, player.getMainHandItem(), InteractionHand.MAIN_HAND,
                            new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false));
                    helper.assertTrue(rig.level.getBlockState(floor.above()).isAir(), "survival places nothing");
                    rig.dungeon().setFlag("open", true, false);
                    helper.assertTrue(rig.state(0, 0, 4).isAir(), "the engine opens its gate");
                    rig.dungeon().setFlag("open", false, false);
                    helper.assertTrue(rig.state(0, 0, 4).is(Blocks.IRON_BARS), "and closes it");

                    Vec3 inside = Vec3.atBottomCenterOf(rig.world(1, 0, -1));
                    Vec3 outside = Vec3.atBottomCenterOf(rig.world(0, 0, 14));
                    helper.assertTrue(pearl(rig.level, player, outside), "no pearl out");
                    helper.assertTrue(EventHooks.onChorusFruitTeleport(player, outside.x, outside.y, outside.z).isCanceled(),
                            "no chorus out");
                    rig.move(player, 0, 14);
                    helper.assertTrue(pearl(rig.level, player, inside), "no pearl in");
                    helper.assertFalse(pearl(rig.level, player, outside.add(2, 0, 0)), "outside it works");
                    rig.done(player);
                })
                .thenSucceed();
    }

    private static boolean pearl(ServerLevel level, ServerPlayer player, Vec3 to) {
        ThrownEnderpearl pearl = new ThrownEnderpearl(level, player);
        boolean canceled = EventHooks.onEnderPearlLand(player, to.x, to.y, to.z, pearl, 5.0F,
                BlockHitResult.miss(to, Direction.UP, BlockPos.containing(to))).isCanceled();
        pearl.discard();
        return canceled;
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void aDeathInTheDungeonRespawnsAtTheHearthAndKeepsTheBed(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "respawn", 80, plan -> plan.hearths.add(HEARTH));
        ServerPlayer player = rig.player(3, -2);
        BlockPos bed = rig.world(0, 0, 16);
        BlockPos foot = rig.world(0, 0, 15);
        Direction towardsHead = Direction.getNearest(bed.getX() - foot.getX(), 0, bed.getZ() - foot.getZ());
        BlockState red = Blocks.RED_BED.defaultBlockState().setValue(BedBlock.FACING, towardsHead);
        rig.level.setBlockAndUpdate(foot, red.setValue(BedBlock.PART, BedPart.FOOT));
        rig.level.setBlockAndUpdate(bed, red.setValue(BedBlock.PART, BedPart.HEAD));
        // A real bed, not forced: vanilla keeps it as the spawn point only while it is there.
        player.setRespawnPosition(Level.OVERWORLD, bed, 0.0F, false, false);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(Hearths.checkpoint(player),
                        new DungeonCheckpoint(rig.id, HEARTH.id()), "lit by walking in"))
                .thenExecute(() -> {
                    rig.move(player, -2, 2);
                    player.kill();
                    ServerPlayer respawned = rig.level.getServer().getPlayerList().respawn(player, false, Entity.RemovalReason.KILLED);
                    Vec3 hearth = Vec3.atBottomCenterOf(rig.world(HEARTH.respawn().getX(), HEARTH.respawn().getY(), HEARTH.respawn().getZ()));
                    helper.assertTrue(respawned.position().closerThan(hearth, 0.01), "up at the hearth: " + respawned.position());
                    helper.assertValueEqual(respawned.getRespawnPosition(), bed, "the bed is still the spawn point");
                    helper.assertValueEqual(Hearths.checkpoint(respawned).hearth(), HEARTH.id(), "the hearth still knows them");
                    rig.done(respawned);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 400)
    public static void aFallIntoTheAbyssThrowsThePlayerBackAliveWithEverything(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "catch", 100, plan -> {
            plan.hearths.add(HEARTH);
            plan.catchVolumes.add(new BoundingBox(-4, -8, -4, 4, -3, 4));
        });
        ServerPlayer player = rig.player(3, -2);
        // A mock player is never ticked by a connection, so its spawn protection would never run out.
        for (int i = 0; i <= 60; i++) {
            player.tick();
        }
        player.getInventory().add(new ItemStack(Items.DIAMOND_SWORD));
        player.getInventory().add(new ItemStack(Items.BREAD, 5));
        Vec3 hearth = Vec3.atBottomCenterOf(rig.world(HEARTH.respawn().getX(), HEARTH.respawn().getY(), HEARTH.respawn().getZ()));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(Hearths.checkpoint(player).hearth(), HEARTH.id(), "lit"))
                .thenExecute(() -> {
                    player.setHealth(3.0F);
                    rig.move(player, 0, 0);
                    player.teleportTo(player.getX(), rig.world(0, -6, 0).getY(), player.getZ());
                })
                .thenWaitUntil(() -> helper.assertTrue(player.position().closerThan(hearth, 0.01), "back at the hearth"))
                .thenExecute(() -> {
                    helper.assertTrue(player.isAlive(), "alive");
                    helper.assertValueEqual(player.getHealth(), 1.0F, "a few hearts, never the last one");
                    helper.assertValueEqual(player.getInventory().countItem(Items.BREAD), 5, "bread kept");
                    helper.assertValueEqual(player.getInventory().countItem(Items.DIAMOND_SWORD), 1, "sword kept");
                    rig.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_arena", timeoutTicks = 800)
    public static void theDungeonReadsItsArenaFightThenWonOnce(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, 40, 1)), Direction.SOUTH);
        ARENA_TEMPLE.build(new TempleCanvas(level, site, ARENA_TEMPLE.layout(), site.world(ARENA_TEMPLE.layout().bounds()),
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
        WardenArena arena = WardenArenas.of(level).add(level, "gametest_d4_arena", WardenKind.VEIL, ARENA_DEFINITION, site);
        Counter won = new Counter("arena.won");
        DungeonPlan plan = new PlanBuilder(site, new BoundingBox(-6, -12, -6, 6, -3, 8)).build();
        DungeonInstance dungeon = Dungeons.of(level).add("gametest_d4_arena", plan, arena.id(), List.of(won));
        Rig.force(level, site, true);
        ServerPlayer player = GameTestPlayers.survival(helper);
        Vec3 at = site.world(new Vec3(1.5, 0.0, 1.5));
        player.teleportTo(at.x, at.y, at.z);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(dungeon.flag("arena.idle"), "asleep: idle"))
                .thenExecute(() -> helper.assertTrue(arena.wake(level, true), "wakes"))
                .thenWaitUntil(() -> helper.assertTrue(dungeon.flag("arena.fight") && !dungeon.flag("arena.idle"), "fight"))
                .thenExecute(() -> {
                    SealWarden warden = arena.warden(level);
                    warden.setNoAi(true);
                    arena.victory(level, warden);
                })
                .thenWaitUntil(() -> helper.assertTrue(dungeon.isPermanent("arena.won"), "won, for good"))
                .thenWaitUntil(() -> helper.assertTrue(arena.isIdle() && dungeon.flag("arena.idle"), "asleep again"))
                .thenExecute(() -> {
                    helper.assertFalse(dungeon.flag("arena.fight"), "no fight");
                    helper.assertValueEqual(won.on, 1, "arena.won came once");
                    SealWarden statue = arena.warden(level);
                    WardenArenas.of(level).remove(level, arena.id());
                    if (statue != null) {
                        statue.discard();
                    }
                    Dungeons.of(level).remove(dungeon.id());
                    Rig.force(level, site, false);
                    GameTestPlayers.remove(helper, player);
                })
                .thenSucceed();
    }

    /**
     * Only a hanging lantern may be placed (decision 35, 2026-12-10), and it goes at the reset; no stone, no torch, no
     * standing lantern. Runs only once the tag has its lanterns (D5b); without them there is nothing to place.
     */
    @GameTest(template = "gametest/empty", batch = BATCH + "_tag", timeoutTicks = 200)
    public static void onlyAHangingLanternMayBePlacedAndItGoesAtTheReset(GameTestHelper helper) {
        if (BuiltInRegistries.BLOCK.getTag(LightPlacing.LIGHT_SOURCES).map(tag -> tag.size() == 0).orElse(true)) {
            helper.succeed();
            return;
        }
        ServerLevel level = helper.getLevel();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, 40, 1)), Direction.SOUTH);
        ARENA_TEMPLE.build(new TempleCanvas(level, site, ARENA_TEMPLE.layout(), site.world(ARENA_TEMPLE.layout().bounds()),
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
        WardenArena arena = WardenArenas.of(level).add(level, "gametest_d4_tag", WardenKind.VEIL, ARENA_DEFINITION, site);
        DungeonPlan plan = new PlanBuilder(site, new BoundingBox(-6, -12, -6, 6, -3, 8)).build();
        DungeonInstance dungeon = Dungeons.of(level).add("gametest_d4_tag", plan, arena.id(), List.of());
        Rig.force(level, site, true);
        ServerPlayer player = GameTestPlayers.survival(helper);
        Vec3 at = site.world(new Vec3(1.5, 0.0, 1.5));
        player.teleportTo(at.x, at.y, at.z);
        BlockPos floor = site.world(2, -1, 2);
        BlockHitResult top = new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE, 4));
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, top);
        helper.assertTrue(level.getBlockState(floor.above()).isAir(), "no stone in the temple");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH, 4));
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, top);
        helper.assertTrue(level.getBlockState(floor.above()).isAir(), "no torch on the floor");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LANTERN, 4));
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, top);
        helper.assertTrue(level.getBlockState(floor.above()).isAir(), "no standing lantern");
        // A ceiling to hang from (set by the test, not by a player): the lantern goes under it.
        BlockPos ceiling = site.world(2, 2, 2);
        level.setBlock(ceiling, Blocks.STONE.defaultBlockState(), Block.UPDATE_ALL);
        BlockHitResult under = new BlockHitResult(Vec3.atCenterOf(ceiling).add(0, -0.5, 0), Direction.DOWN, ceiling, false);
        player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, under);
        BlockState hung = level.getBlockState(ceiling.below());
        helper.assertTrue(hung.is(Blocks.LANTERN) && hung.getValue(LanternBlock.HANGING), "a hanging lantern is fine: " + hung);
        dungeon.resetAll();
        helper.assertTrue(level.getBlockState(ceiling.below()).isAir(), "gone at the reset");
        level.setBlock(ceiling, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        WardenArenas.of(level).remove(level, arena.id());
        Dungeons.of(level).remove(dungeon.id());
        Rig.force(level, site, false);
        GameTestPlayers.remove(helper, player);
        helper.succeed();
    }

    // ------------------------------------------------------------------------------------------------ rig

    /** In local coordinates: block (3, 0, -3), up at (3, 0, -2) looking west, lit in the corner round it. */
    private static final HearthSpec HEARTH = new HearthSpec("h1", new BlockPos(3, 0, -3), new BlockPos(3, 0, -2), 90.0F,
            new BoundingBox(2, 0, -4, 4, 2, -2));

    /** A 3 wide, 3 high iron bars gate in the hall's south wall (z = 4). */
    private static MechanismSpec gate(String id, List<String> opensWhen, boolean permanent) {
        return new MechanismSpec(id, "swap", "hall", new BoundingBox(-1, 0, 4, 1, 2, 4), Direction.SOUTH, opensWhen, permanent,
                Map.of("closed", "minecraft:iron_bars"));
    }

    /** A plan round a site, protected as a whole; {@link #hall()} adds the section "hall" (zone: hall and abyss, restore: hall and floor). */
    private static final class PlanBuilder {
        final WardenSite site;
        final BoundingBox bounds;
        final List<MechanismSpec> mechanisms = new ArrayList<>();
        final List<HearthSpec> hearths = new ArrayList<>();
        final List<BoundingBox> catchVolumes = new ArrayList<>();
        final List<SectionSpec> sections = new ArrayList<>();

        PlanBuilder(WardenSite site, BoundingBox bounds) {
            this.site = site;
            this.bounds = bounds;
        }

        PlanBuilder hall() {
            sections.add(new SectionSpec("hall", List.of(new BoundingBox(-4, -8, -4, 4, 3, 4)),
                    List.of(new BoundingBox(-4, -1, -4, 4, 3, 4))));
            return this;
        }

        DungeonPlan build() {
            return new DungeonPlan(1, WardenKind.VEIL, site, bounds, List.of(), sections, mechanisms, List.of(),
                    List.of(), hearths, List.of(bounds), catchVolumes, Map.of());
        }
    }

    private record Rig(GameTestHelper helper, ServerLevel level, String id, WardenSite site, DungeonPlan plan) {
        /** A stone hall 9 x 9 (floor at y -1, walls 4 high, open towards z = 4) with an abyss below. */
        static Rig create(GameTestHelper helper, String name, int height, Consumer<PlanBuilder> design) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, height, 1)), Direction.SOUTH);
            fill(level, site, -5, -9, -5, 5, 5, 5, Blocks.AIR.defaultBlockState());
            fill(level, site, -5, -1, -5, 5, -1, 5, Blocks.STONE.defaultBlockState());
            fill(level, site, -5, 0, -5, 5, 3, 5, Blocks.STONE.defaultBlockState());
            fill(level, site, -4, 0, -4, 4, 3, 4, Blocks.AIR.defaultBlockState());
            fill(level, site, -1, 0, 4, 1, 2, 5, Blocks.AIR.defaultBlockState());
            // Somewhere to stand outside, still near.
            fill(level, site, -1, -1, 12, 3, -1, 16, Blocks.STONE.defaultBlockState());
            PlanBuilder builder = new PlanBuilder(site, new BoundingBox(-5, -9, -5, 5, 5, 5)).hall();
            design.accept(builder);
            DungeonPlan plan = builder.build();
            String id = "gametest_d4_" + name;
            Dungeons.of(level).add(id, plan, null, List.of());
            force(level, site, true);
            return new Rig(helper, level, id, site, plan);
        }

        private static void fill(ServerLevel level, WardenSite site, int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
            BoundingBox box = site.world(new BoundingBox(x0, y0, z0, x1, y1, z1));
            BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                    .forEach(pos -> level.setBlock(pos, state, 2));
        }

        /**
         * Entities tick only with the chunks round them loaded; forced chunks are loaded at once. Counted
         * ({@link ForcedChunks}): the halls of the batch stand in the same chunks.
         */
        static void force(ServerLevel level, WardenSite site, boolean forced) {
            ChunkPos middle = new ChunkPos(site.origin());
            if (forced) {
                ForcedChunks.hold(level, middle, 2);
            } else {
                ForcedChunks.release(level, middle, 2);
            }
        }

        DungeonInstance dungeon() {
            return Dungeons.of(level).find(id);
        }

        BlockPos world(int x, int y, int z) {
            return site.world(x, y, z);
        }

        BlockState state(int x, int y, int z) {
            return level.getBlockState(world(x, y, z));
        }

        List<BlockState> states(MechanismSpec spec) {
            BoundingBox box = site.world(spec.box());
            List<BlockState> states = new ArrayList<>();
            BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                    .forEach(pos -> states.add(level.getBlockState(pos)));
            return states;
        }

        ServerPlayer player(int x, int z) {
            ServerPlayer player = GameTestPlayers.survival(helper);
            move(player, x, z);
            return player;
        }

        void move(ServerPlayer player, int x, int z) {
            Vec3 at = Vec3.atBottomCenterOf(world(x, 0, z));
            player.teleportTo(at.x, at.y, at.z);
            player.setDeltaMovement(Vec3.ZERO);
        }

        void done(ServerPlayer player) {
            Hearths.forget(player);
            Dungeons.of(level).remove(id);
            force(level, site, false);
            GameTestPlayers.remove(helper, player);
        }
    }

    /** Counts how often a flag came on. */
    private static final class Counter implements DungeonSystem {
        private final String flag;
        int on;

        Counter(String flag) {
            this.flag = flag;
        }

        @Override
        public String id() {
            return "gametest_counter";
        }

        @Override
        public void onFlag(DungeonContext c, String changed, boolean isOn) {
            if (changed.equals(flag) && isOn) {
                on++;
            }
        }
    }

    // The arena: the court of SealWardenGameTests (13 x 13, a gate in front) with the placeholder warden.
    private static final TempleDesign ARENA_TEMPLE = new SmallTemple();
    private static final WardenDefinition ARENA_DEFINITION = new WardenDefinition(() -> ModWardens.DUMMY_WARDEN.get(),
            () -> ARENA_TEMPLE);

    private static final class SmallTemple implements TempleDesign {
        private final TempleLayout layout = new TempleLayout(
                new BoundingBox(-6, -2, -6, 6, 6, 8),
                new BoundingBox(-4, -1, -4, 4, 5, 4),
                BlockPos.ZERO,
                List.of(new BlockPos(3, 0, 3), new BlockPos(-3, 0, 3), new BlockPos(-3, 0, -3), new BlockPos(3, 0, -3)),
                List.of(new TempleLayout.Gate(new BoundingBox(-1, 0, 5, 1, 2, 5), Blocks.IRON_BARS.defaultBlockState())),
                List.of(new BoundingBox(-4, -2, -4, 4, 4, 4)),
                List.of(new BoundingBox(-6, -2, -6, 6, 6, 8)),
                new BlockPos(0, 0, 7));

        @Override
        public TempleLayout layout() {
            return layout;
        }

        @Override
        public void build(TempleCanvas canvas) {
            canvas.fill(-6, -2, -6, 6, -2, 8, Blocks.STONE.defaultBlockState());
            canvas.fill(-6, -1, -6, 6, -1, 8, Blocks.SMOOTH_STONE.defaultBlockState());
            canvas.fill(-6, 0, -6, 6, 6, 8, Blocks.AIR.defaultBlockState());
            canvas.fill(-5, 0, -5, 5, 3, 5, Blocks.STONE_BRICKS.defaultBlockState());
            canvas.fill(-4, 0, -4, 4, 3, 4, Blocks.AIR.defaultBlockState());
            canvas.fill(-1, 0, 5, 1, 2, 5, Blocks.AIR.defaultBlockState());
            for (BlockPos pedestal : layout.pedestals()) {
                canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
            }
        }
    }
}
