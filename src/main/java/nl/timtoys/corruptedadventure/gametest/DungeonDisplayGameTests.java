package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.AfterBatch;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.anim.MechanismAnimator;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Moving mechanisms (D4b): three iron bars gates side by side in a wall, one per motion (slide up, sink, dissolve), opened
 * and closed by one flag. Opening empties the gap at once and shows displays leaving; closing shows displays coming and puts
 * the bars in at the end; afterwards no display is left. A restart in the middle (the running track forgotten, the dungeon
 * loaded again) leaves no orphan and the end state the flags ask for. Each test builds its own wall at its own height.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonDisplayGameTests {
    private static final String BATCH = "dungeon_d4b";
    private static final String FLAG = "open";
    /** In local coordinates; the wall is z = 3. */
    private static final BoundingBox SLIDE = new BoundingBox(-6, 0, 3, -4, 2, 3);
    private static final BoundingBox SINK = new BoundingBox(-1, 0, 3, 1, 2, 3);
    private static final BoundingBox DISSOLVE = new BoundingBox(4, 0, 3, 6, 2, 3);
    /** What the budget test changed, for {@link #afterTheBudget} (also after a failure or a timeout). */
    private static int budgetBefore = -1;
    @Nullable
    private static Rig budgetRig;

    private DungeonDisplayGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void threeMotionsOpenAndCloseAndLeaveNoDisplays(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "motions", 20);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.all(Blocks.IRON_BARS), "the gates are applied closed"))
                .thenExecute(() -> {
                    rig.dungeon().setFlag(FLAG, true, false);
                    helper.assertTrue(rig.allAir(), "opening empties the gaps at once");
                    for (BoundingBox gate : List.of(SLIDE, SINK, DISSOLVE)) {
                        helper.assertValueEqual(rig.displays(gate), 9, "a display per bar leaves");
                    }
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.displaysAll(), 0, "displays gone after the motion"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.allAir(), "open");
                    rig.dungeon().setFlag(FLAG, false, false);
                    helper.assertTrue(rig.allAir(), "closing: no bars yet while the displays come");
                    helper.assertValueEqual(rig.displaysAll(), 27, "a display per bar comes");
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.all(Blocks.IRON_BARS), "the bars are in at the end"))
                .thenWaitUntil(() -> helper.assertValueEqual(rig.displaysAll(), 0, "and the displays gone"))
                .thenExecute(rig::done)
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void aRestartMidwayLeavesNoOrphansAndTheEndStateOfTheFlags(GameTestHelper helper) {
        Rig rig = Rig.create(helper, "restart", 40);
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.all(Blocks.IRON_BARS), "the gates are applied closed"))
                .thenExecute(() -> rig.dungeon().setFlag(FLAG, true, false))
                // Checked in the same tick: the reloaded dungeon applies its gates at its first presence check.
                .thenExecuteAfter(6, () -> {
                    rig.restart();
                    helper.assertTrue(rig.displaysAll() > 0, "orphans left by the restart");
                })
                .thenWaitUntil(() -> helper.assertValueEqual(rig.displaysAll(), 0, "swept when the gates are applied again"))
                .thenExecute(() -> {
                    helper.assertTrue(rig.allAir(), "open, as the flag says");
                    rig.dungeon().setFlag(FLAG, false, false);
                })
                .thenExecuteAfter(6, () -> {
                    rig.restart();
                    helper.assertTrue(rig.allAir(), "closing was cut off before the bars went in");
                })
                .thenWaitUntil(() -> helper.assertTrue(rig.all(Blocks.IRON_BARS), "closed, as the flag says"))
                .thenExecute(() -> {
                    helper.assertValueEqual(rig.displaysAll(), 0, "no orphan");
                    // One saved with its chunk comes back on load: it never joins.
                    Display.BlockDisplay orphan = EntityType.BLOCK_DISPLAY.create(rig.level);
                    helper.assertTrue(orphan != null, "a display");
                    BlockPos at = rig.world(0, 1, 0);
                    orphan.moveTo(at.getX(), at.getY(), at.getZ(), 0.0F, 0.0F);
                    orphan.addTag(MechanismAnimator.DISPLAY_TAG);
                    helper.assertFalse(rig.level.addFreshEntity(orphan), "an orphan does not join");
                    rig.done();
                })
                .thenSucceed();
    }

    /** Over the budget a gate moves instantly: the bars go at once and no display shows. Own batch: it changes the config. */
    @GameTest(template = "gametest/empty", batch = BATCH + "_budget", timeoutTicks = 200)
    public static void overTheBudgetAGateMovesInstantly(GameTestHelper helper) {
        budgetBefore = ServerConfig.DUNGEONS.maxActiveDisplays.get();
        ServerConfig.DUNGEONS.maxActiveDisplays.set(8);
        Rig rig = Rig.create(helper, "budget", 20);
        budgetRig = rig;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(rig.all(Blocks.IRON_BARS), "the gates are applied closed"))
                .thenExecute(() -> {
                    rig.dungeon().setFlag(FLAG, true, false);
                    helper.assertTrue(rig.allAir(), "open at once");
                    helper.assertValueEqual(rig.displaysAll(), 0, "9 bars a gate > 8: no displays");
                    rig.dungeon().setFlag(FLAG, false, false);
                    helper.assertTrue(rig.all(Blocks.IRON_BARS), "and closed at once");
                })
                .thenSucceed();
    }

    /** The budget back and the rig gone however the budget test ended, or later batches fail on its leftovers. */
    @AfterBatch(batch = BATCH + "_budget")
    public static void afterTheBudget(ServerLevel level) {
        if (budgetBefore >= 0) {
            ServerConfig.DUNGEONS.maxActiveDisplays.set(budgetBefore);
            budgetBefore = -1;
        }
        if (budgetRig != null) {
            budgetRig.done();
            budgetRig = null;
        }
    }

    // ------------------------------------------------------------------------------------------------ rig

    private record Rig(GameTestHelper helper, ServerLevel level, String id, WardenSite site, DungeonPlan plan,
                       ServerPlayer player) {
        /** A stone floor and a wall (z = 3) with the three gates; a survival player in front of them. */
        static Rig create(GameTestHelper helper, String name, int height) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, height, 1)), Direction.SOUTH);
            fill(level, site, -8, -5, -4, 8, 8, 5, Blocks.AIR.defaultBlockState());
            fill(level, site, -8, -1, -4, 8, -1, 5, Blocks.STONE.defaultBlockState());
            fill(level, site, -8, 0, 3, 8, 6, 3, Blocks.STONE.defaultBlockState());
            List<MechanismSpec> gates = new ArrayList<>();
            gates.add(gate("slide", SLIDE, "slide:0,4,0:20"));
            gates.add(gate("sink", SINK, "sink:3:20"));
            gates.add(gate("dissolve", DISSOLVE, "dissolve:20"));
            for (MechanismSpec gate : gates) {
                BoundingBox box = site.world(gate.box());
                BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                        .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2));
            }
            BoundingBox bounds = new BoundingBox(-8, -5, -4, 8, 8, 5);
            DungeonPlan plan = new DungeonPlan(1, WardenKind.VEIL, site, bounds, List.of(),
                    List.of(new SectionSpec("hall", List.of(bounds), List.of())), gates, List.of(), List.of(), List.of(),
                    List.of(bounds), List.of(), Map.of());
            String id = "gametest_d4b_" + name;
            Dungeons.of(level).add(id, plan, null, List.of());
            force(level, site, true);
            ServerPlayer player = GameTestPlayers.survival(helper);
            Vec3 at = Vec3.atBottomCenterOf(site.world(0, 0, -2));
            player.teleportTo(at.x, at.y, at.z);
            return new Rig(helper, level, id, site, plan, player);
        }

        private static MechanismSpec gate(String id, BoundingBox box, String anim) {
            return new MechanismSpec(id, "swap", "hall", box, Direction.SOUTH, List.of(FLAG), false,
                    Map.of("closed", "minecraft:iron_bars", "anim", anim));
        }

        private static void fill(ServerLevel level, WardenSite site, int x0, int y0, int z0, int x1, int y1, int z1,
                                 BlockState state) {
            BoundingBox box = site.world(new BoundingBox(x0, y0, z0, x1, y1, z1));
            BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                    .forEach(pos -> level.setBlock(pos, state, 2));
        }

        /**
         * Entities tick only with the chunks round them loaded; forced chunks are loaded at once. Counted
         * ({@link ForcedChunks}): the halls of the batch stand in the same chunks.
         */
        private static void force(ServerLevel level, WardenSite site, boolean forced) {
            ChunkPos middle = new ChunkPos(site.origin());
            if (forced) {
                ForcedChunks.hold(level, middle, 1);
            } else {
                ForcedChunks.release(level, middle, 1);
            }
        }

        DungeonInstance dungeon() {
            return Dungeons.of(level).find(id);
        }

        BlockPos world(int x, int y, int z) {
            return site.world(x, y, z);
        }

        boolean all(Block block) {
            for (MechanismSpec gate : plan.mechanisms()) {
                BoundingBox box = site.world(gate.box());
                for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                    if (!level.getBlockState(pos).is(block)) {
                        return false;
                    }
                }
            }
            return true;
        }

        boolean allAir() {
            return all(Blocks.AIR);
        }

        int displays(BoundingBox local) {
            return level.getEntitiesOfClass(Display.BlockDisplay.class, AABB.of(site.world(local)).inflate(0.5),
                    display -> display.getTags().contains(MechanismAnimator.DISPLAY_TAG)).size();
        }

        int displaysAll() {
            return displays(SLIDE) + displays(SINK) + displays(DISSOLVE);
        }

        /** As a server restart in the middle: the running tracks are lost, the dungeon is saved and loaded again. */
        void restart() {
            for (MechanismSpec gate : plan.mechanisms()) {
                MechanismAnimator.forget(level, site.world(gate.box()));
            }
            Dungeons.of(level).reload(id);
        }

        void done() {
            Dungeons.of(level).remove(id);
            force(level, site, false);
            GameTestPlayers.remove(helper, player);
        }
    }
}
