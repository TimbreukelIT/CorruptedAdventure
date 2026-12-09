package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;
import nl.timtoys.corruptedadventure.entity.warden.SealProgress;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.List;

/**
 * The shared base of the seal wardens: the ritual, the gates, the phases, the victory with its credit, giving up with the
 * restore, and the temple's protection. Each test builds a small temple of its own high above the test area (with the
 * placeholder warden, whose AI is off), so a kind's real temple and warden do not matter. Own batches: the arenas are
 * wider than the space between tests.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SealWardenGameTests {
    private static final int HEIGHT = 40;
    private static final TempleDesign TEMPLE = new SmallTemple();
    private static final WardenDefinition DEFINITION = new WardenDefinition(() -> ModWardens.DUMMY_WARDEN.get(), () -> TEMPLE);

    private SealWardenGameTests() {
    }

    // The fight itself takes ~350 ticks, and the warden's chunk may start ticking entities only after a few hundred of
    // the test server's flat-out ticks. A time-out here leaves the court and its player behind for the next tests.
    @GameTest(template = "gametest/empty", batch = "warden_ritual", timeoutTicks = 2000)
    public static void fourKeysWakeItBehindClosedGatesAndAVictoryBreaksTheSeal(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "ritual", WardenKind.SUN);
        ServerPlayer player = setup.player(1.5, 1.5);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(WardenKind.SUN.keyItem(), 6));
        for (int i = 0; i < TempleLayout.PEDESTALS; i++) {
            BlockPos pedestal = setup.arena.pedestal(i);
            setup.level.getBlockState(pedestal).useItemOn(player.getMainHandItem(), setup.level, player,
                    InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pedestal), Direction.UP, pedestal, false));
        }
        helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "keys left");
        helper.assertTrue(setup.arena.isFighting(), "the fourth key wakes it");
        helper.assertTrue(setup.level.getBlockState(setup.gate()).is(Blocks.IRON_BARS), "gates closed");
        SealWarden warden = setup.arena.warden(setup.level);
        helper.assertTrue(warden != null && warden.state() == WardenState.WAKING, "awakening");
        warden.setNoAi(true);
        helper.assertFalse(warden.hurt(setup.level.damageSources().playerAttack(player), 50.0F), "awakening: no damage");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(warden.state(), WardenState.ACTIVE, "state"))
                .thenExecute(() -> {
                    helper.assertFalse(warden.hurt(setup.level.damageSources().lava(), 50.0F), "only fighters hurt it");
                    warden.setHealth(warden.getMaxHealth() * 0.5F);
                })
                .thenWaitUntil(() -> helper.assertValueEqual(warden.phase(), 2, "phase below 65%"))
                .thenExecute(() -> {
                    helper.assertFalse(warden.hurt(setup.level.damageSources().playerAttack(player), 5.0F), "phase change");
                })
                .thenWaitUntil(() -> helper.assertFalse(warden.isChangingPhase(), "phase 2 started"))
                .thenExecute(() -> {
                    warden.setHealth(1.0F);
                    warden.invulnerableTime = 0;
                })
                .thenWaitUntil(() -> {
                    helper.assertValueEqual(warden.phase(), 3, "the last phase");
                    helper.assertFalse(warden.isChangingPhase(), "phase 3 started");
                })
                .thenExecute(() -> {
                    warden.invulnerableTime = 0;
                    helper.assertTrue(warden.hurt(setup.level.damageSources().playerAttack(player), 100.0F), "the last hit");
                    helper.assertTrue(SealProgress.isBroken(player, WardenKind.SUN), "seal broken");
                    helper.assertFalse(SealProgress.isBroken(player, WardenKind.VEIL), "only this seal");
                    helper.assertTrue(player.totalExperience > 0, "experience");
                })
                .thenWaitUntil(() -> helper.assertTrue(setup.arena.isIdle(), "restored after the victory"))
                .thenExecuteAfter(25, () -> {
                    helper.assertTrue(setup.level.getBlockState(setup.gate()).isAir(), "gates open");
                    helper.assertValueEqual(setup.arena.filledPedestals(), 0, "pedestals");
                    helper.assertFalse(setup.level.getBlockState(setup.arena.pedestal(0)).getValue(SealPedestalBlock.FILLED),
                            "pedestal block empty");
                    SealWarden statue = setup.arena.warden(setup.level);
                    helper.assertTrue(statue != null && statue != warden && statue.state() == WardenState.SLEEPING,
                            "a new statue");
                    setup.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = "warden_give_up", timeoutTicks = 300)
    public static void whenItsFightersDieTheArenaIsRestoredAndItSleepsHealed(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "give_up", WardenKind.VEIL);
        ServerPlayer player = setup.player(1.5, 1.5);
        helper.assertTrue(setup.arena.wake(setup.level, false), "wakes");
        SealWarden warden = setup.arena.warden(setup.level);
        warden.setNoAi(true);
        BlockPos floor = setup.arena.site().world(2, -1, 0);
        BlockPos water = setup.arena.site().world(0, 1, 2);
        setup.level.setBlockAndUpdate(floor, Blocks.AIR.defaultBlockState());
        setup.level.setBlockAndUpdate(water, Blocks.WATER.defaultBlockState());
        ServerPlayer late = setup.player(-1.5, -1.5);
        helper.startSequence()
                .thenExecuteAfter(warden.wakeTicks() + 5, () -> {
                    helper.assertFalse(setup.arena.isInArena(late.position()), "a latecomer is put outside");
                    warden.setHealth(warden.getMaxHealth() * 0.8F);
                    // Dying counts in another dimension too.
                    ServerLevel nether = setup.level.getServer().getLevel(Level.NETHER);
                    player.teleportTo(nether, 0.5, 100.0, 0.5, 0.0F, 0.0F);
                    // Without a client the change is never confirmed, and until then a player cannot be hurt.
                    player.hasChangedDimension();
                    player.kill();
                    helper.assertValueEqual(setup.arena.fate(player.getUUID()), WardenArena.Fate.DEAD, "fate");
                })
                .thenWaitUntil(() -> helper.assertTrue(setup.arena.isIdle(), "given up"))
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(setup.level.getBlockState(floor).is(Blocks.SMOOTH_STONE), "floor back");
                    helper.assertTrue(setup.level.getBlockState(water).isAir(), "water gone");
                    helper.assertTrue(setup.level.getBlockState(setup.arena.site().world(0, 0, 2)).getFluidState().isEmpty(),
                            "flow gone");
                    helper.assertValueEqual(warden.state(), WardenState.SLEEPING, "asleep");
                    helper.assertValueEqual(warden.getHealth(), warden.getMaxHealth(), "healed");
                    helper.assertFalse(SealProgress.isBroken(player, WardenKind.VEIL), "no credit");
                    GameTestPlayers.remove(helper, late);
                    setup.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = "warden_restore", timeoutTicks = 200)
    public static void aBigRestoreSpreadsOverTicksAndHoldsOffTheRitual(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "restore", WardenKind.UNBOUND);
        ServerPlayer player = setup.player(1.5, 1.5);
        helper.assertTrue(setup.arena.wake(setup.level, false), "wakes");
        setup.arena.warden(setup.level).setNoAi(true);
        BlockPos.betweenClosed(setup.arena.site().world(-4, -1, -4), setup.arena.site().world(4, -1, 4))
                .forEach(pos -> setup.level.setBlockAndUpdate(pos, Blocks.NETHERRACK.defaultBlockState()));
        int budget = ServerConfig.WARDENS.restoreBlocksPerTick.get();
        ServerConfig.WARDENS.restoreBlocksPerTick.set(20);
        setup.arena.reset(setup.level);
        helper.assertTrue(setup.arena.isRestoring(), "81 blocks do not fit in one tick of 20");
        helper.assertFalse(setup.arena.wake(setup.level, false), "no ritual while restoring");
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(setup.arena.isRestoring(), "done"))
                .thenExecute(() -> {
                    ServerConfig.WARDENS.restoreBlocksPerTick.set(budget);
                    BlockPos.betweenClosed(setup.arena.site().world(-4, -1, -4), setup.arena.site().world(4, -1, 4))
                            .forEach(pos -> helper.assertTrue(setup.level.getBlockState(pos).is(Blocks.SMOOTH_STONE), "floor back"));
                    setup.done(player);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = "warden_protect", timeoutTicks = 200)
    public static void theTempleIsProtectedOutsideCreative(GameTestHelper helper) {
        Setup setup = Setup.create(helper, "protect", WardenKind.ASH);
        ServerPlayer player = setup.player(1.5, 1.5);
        BlockPos floor = setup.arena.site().world(1, -1, 1);
        player.gameMode.destroyBlock(floor);
        helper.assertTrue(setup.level.getBlockState(floor).is(Blocks.SMOOTH_STONE), "survival breaks nothing");
        setup.level.explode(null, floor.getX() + 0.5, floor.getY() + 1.5, floor.getZ() + 0.5, 4.0F, Level.ExplosionInteraction.TNT);
        helper.assertTrue(setup.level.getBlockState(floor).is(Blocks.SMOOTH_STONE), "explosions break nothing");
        // A source just outside the temple's side, open towards it.
        BlockPos outside = setup.arena.site().world(7, 0, 0);
        BlockPos inside = setup.arena.site().world(6, 0, 0);
        setup.level.setBlockAndUpdate(inside, Blocks.AIR.defaultBlockState());
        setup.level.setBlockAndUpdate(outside.below(), Blocks.STONE.defaultBlockState());
        setup.level.setBlockAndUpdate(outside, Blocks.WATER.defaultBlockState());
        helper.startSequence()
                .thenExecuteAfter(30, () -> {
                    helper.assertTrue(setup.level.getBlockState(inside).isAir(), "no water flows in");
                    setup.level.setBlockAndUpdate(outside, Blocks.AIR.defaultBlockState());
                    player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    player.gameMode.destroyBlock(floor);
                    helper.assertTrue(setup.level.getBlockState(floor).isAir(), "creative may");
                    setup.done(player);
                })
                .thenSucceed();
    }

    private record Setup(GameTestHelper helper, ServerLevel level, WardenArena arena) {
        static Setup create(GameTestHelper helper, String name, WardenKind kind) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
            TEMPLE.build(new TempleCanvas(level, site, TEMPLE.layout(), site.world(TEMPLE.layout().bounds()),
                    level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
            WardenArena arena = WardenArenas.of(level).add(level, "gametest_" + name, kind, DEFINITION, site);
            Setup setup = new Setup(helper, level, arena);
            setup.force(true);
            return setup;
        }

        /**
         * Entities tick only once the chunks two around theirs are loaded, which the test server's flat-out ticks do not
         * wait for: each forced chunk is loaded at once.
         */
        private void force(boolean forced) {
            ChunkPos middle = new ChunkPos(arena.site().origin());
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    level.setChunkForced(middle.x + x, middle.z + z, forced);
                }
            }
        }

        ServerPlayer player(double x, double z) {
            ServerPlayer player = GameTestPlayers.survival(helper);
            Vec3 at = arena.site().world(new Vec3(x, 0.0, z));
            player.teleportTo(at.x, at.y, at.z);
            return player;
        }

        BlockPos gate() {
            return arena.site().world(0, 0, 5);
        }

        void done(ServerPlayer player) {
            SealWarden warden = arena.warden(level);
            WardenArenas.of(level).remove(level, arena.id());
            if (warden != null) {
                warden.discard();
            }
            force(false);
            GameTestPlayers.remove(helper, player);
        }
    }

    /** A 13 x 13 court: floor, a rim wall with a gate in front. */
    private static final class SmallTemple implements TempleDesign {
        private final TempleLayout layout = new TempleLayout(
                new BoundingBox(-6, -2, -6, 6, 6, 8),
                new BoundingBox(-4, -1, -4, 4, 5, 4),
                BlockPos.ZERO,
                List.of(new BlockPos(3, 0, 3), new BlockPos(-3, 0, 3), new BlockPos(-3, 0, -3), new BlockPos(3, 0, -3)),
                List.of(new TempleLayout.Gate(new BoundingBox(-1, 0, 5, 1, 2, 5), Blocks.IRON_BARS.defaultBlockState())),
                List.of(new BoundingBox(-4, -2, -4, 4, 4, 4)),
                List.of(),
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
