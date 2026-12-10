package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import nl.timtoys.corruptedadventure.dungeon.dev.StairShowcase;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonBuilder;
import nl.timtoys.corruptedadventure.dungeon.gen.StairAudit;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.sample.SampleBlueprint;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The engine's sample built by {@link DungeonBuilder} into a tank of water high above the test area (a glass box, the
 * water up to the ground and a stone lid on it): the shell keeps every room dry, and a second build from the same
 * start gives the same blocks.
 * Own batch: the tank is far wider than the space between tests.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonGenGameTests {
    private static final int HEIGHT = 110;
    private static final int TICKS = 200;
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private DungeonGenGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = "dungeon_d1", timeoutTicks = TICKS + 200)
    public static void theSampleKeepsTheWaterOutAndBuildsTheSameTwice(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
        DungeonPlan plan = SampleBlueprint.INSTANCE.embed(new DungeonSite(WardenKind.VEIL, site, Map.of()), FLAT,
                level.getSeed());
        BoundingBox bounds = site.world(plan.bounds());
        BoundingBox tank = bounds.inflatedBy(1);
        int lid = site.origin().getY() - 1;
        fillTank(level, tank, lid);
        build(level, plan, bounds);
        long first = hash(level, bounds);
        // The same start again, as worldgen has it: the surface blend is not idempotent, a build on a build is no test.
        fillTank(level, tank, lid);
        build(level, plan, bounds);
        helper.assertValueEqual(hash(level, bounds), first, "blocks after a second build");
        List<BlockPos> open = open(plan);
        helper.assertTrue(open.size() > 1000, "open voxels: " + open.size());
        helper.startSequence()
                .thenIdle(TICKS)
                .thenExecute(() -> {
                    for (BlockPos pos : open) {
                        if (pos.getY() < lid && !level.getFluidState(pos).isEmpty()) {
                            helper.fail("water at " + pos + " (local " + site.local(pos) + ")");
                        }
                    }
                })
                .thenExecute(() -> {
                    for (BlockPos pos : BlockPos.betweenClosed(tank.minX(), tank.minY(), tank.minZ(), tank.maxX(),
                            tank.maxY(), tank.maxZ())) {
                        level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
                    }
                })
                .thenSucceed();
    }

    /**
     * The stair showcase built turned east, high in the air: every step it means is a bottom stair facing its way up
     * (turned with the site, straight) or a bottom slab, with two blocks a body can pass over it (a mechanism's block
     * counts as gone, as for {@code StairAudit}). Own batch: the showcase is 200 blocks long.
     */
    @GameTest(template = "gametest/empty", batch = "dungeon_stairs", timeoutTicks = 100)
    public static void everyStepOfTheShowcaseIsBuiltAsMeant(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT + 40, 1)), Direction.EAST);
        DungeonPlan plan = StairShowcase.INSTANCE.embed(new DungeonSite(WardenKind.VEIL, site, Map.of()), FLAT, 0L);
        BoundingBox bounds = site.world(plan.bounds());
        clear(level, bounds);
        DungeonBuilder.build(plan, new TempleCanvas(level, plan.site(), plan.bounds(), bounds,
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()), StairShowcase.INSTANCE.style());
        List<String> wrong = new ArrayList<>();
        Map<BlockPos, Voxel> treads = StairAudit.treads(plan);
        for (Map.Entry<BlockPos, Voxel> tread : treads.entrySet()) {
            BlockPos local = tread.getKey();
            Voxel meant = tread.getValue();
            BlockPos pos = site.world(local);
            BlockState state = level.getBlockState(pos);
            boolean right = meant.form() == Form.SLAB
                    ? state.getBlock() instanceof SlabBlock && state.getValue(SlabBlock.TYPE) == SlabType.BOTTOM
                    : state.getBlock() instanceof StairBlock && state.getValue(StairBlock.HALF) == Half.BOTTOM
                    && state.getValue(StairBlock.SHAPE) == StairsShape.STRAIGHT
                    && state.getValue(StairBlock.FACING) == site.rotation().rotate(meant.facing());
            for (int up = 1; up <= StairAudit.HEADROOM && right; up++) {
                BlockPos over = pos.above(up);
                BlockPos overLocal = local.above(up);
                right = level.getBlockState(over).getCollisionShape(level, over).isEmpty()
                        || plan.mechanisms().stream().anyMatch(m -> m.box().isInside(overLocal));
            }
            if (!right) {
                wrong.add(local.toShortString() + " " + meant.form() + "/" + meant.facing() + ": " + state);
            }
        }
        clear(level, bounds);
        helper.assertTrue(treads.size() > 250, "steps: " + treads.size());
        helper.assertTrue(wrong.isEmpty(), wrong.size() + " wrong, e.g. " + wrong.stream().limit(5).toList());
        helper.succeed();
    }

    private static void clear(ServerLevel level, BoundingBox box) {
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
        }
    }

    /** Level, dry ground at the temple's floor. */
    private static final TerrainProbe FLAT = new TerrainProbe() {
        @Override
        public int surface(int x, int z) {
            return 0;
        }

        @Override
        public int floor(int x, int z) {
            return 0;
        }
    };

    /** Glass walls and floor, water up to the ground, a stone lid on it and air above. */
    private static void fillTank(ServerLevel level, BoundingBox tank, int lid) {
        for (BlockPos pos : BlockPos.betweenClosed(tank.minX(), tank.minY(), tank.minZ(), tank.maxX(), tank.maxY(), tank.maxZ())) {
            boolean wall = pos.getX() == tank.minX() || pos.getX() == tank.maxX() || pos.getZ() == tank.minZ()
                    || pos.getZ() == tank.maxZ() || pos.getY() == tank.minY();
            BlockState state = pos.getY() > lid ? Blocks.AIR.defaultBlockState()
                    : wall ? Blocks.GLASS.defaultBlockState()
                    : pos.getY() == lid ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState();
            level.setBlock(pos, state, FLAGS);
        }
    }

    private static void build(ServerLevel level, DungeonPlan plan, BoundingBox bounds) {
        DungeonBuilder.build(plan, new TempleCanvas(level, plan.site(), plan.bounds(), bounds,
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()), SampleBlueprint.INSTANCE.style());
    }

    private static long hash(ServerLevel level, BoundingBox box) {
        long hash = 1;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            hash = 31 * hash + Block.getId(state);
        }
        return hash;
    }

    /** Every open voxel of the dungeon (air, lights, gates), as world positions. */
    private static List<BlockPos> open(DungeonPlan plan) {
        List<BlockPos> open = new ArrayList<>();
        BoundingBox world = plan.site().world(plan.bounds());
        for (int cx = SectionPos.blockToSectionCoord(world.minX()); cx <= SectionPos.blockToSectionCoord(world.maxX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(world.minZ()); cz <= SectionPos.blockToSectionCoord(world.maxZ()); cz++) {
                RoleBuffer b = DungeonBuilder.roles(plan, new ChunkPos(cx, cz));
                if (b == null) {
                    continue;
                }
                BoundingBox core = b.core();
                for (int y = core.minY(); y <= core.maxY(); y++) {
                    for (int z = core.minZ(); z <= core.maxZ(); z++) {
                        for (int x = core.minX(); x <= core.maxX(); x++) {
                            if (b.isSet(x, y, z) && b.get(x, y, z).role().open()) {
                                open.add(plan.site().world(x, y, z));
                            }
                        }
                    }
                }
            }
        }
        return open;
    }
}
