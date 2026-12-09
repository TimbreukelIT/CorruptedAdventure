package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.LakeFeature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.TreeConfiguration;
import net.minecraft.world.level.levelgen.feature.featuresize.TwoLayersFeatureSize;
import net.minecraft.world.level.levelgen.feature.foliageplacers.BlobFoliagePlacer;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.trunkplacers.StraightTrunkPlacer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D3: the feature guard keeps every feature but trees out of a dungeon's underground, and nothing else. */
class DungeonFeatureGuardTest {
    private static final BlockPos INSIDE = new BlockPos(5, 10, 5);
    @SuppressWarnings("deprecation")
    private static final ConfiguredFeature<?, ?> LAKE = new ConfiguredFeature<>(Feature.LAKE, new LakeFeature.Configuration(
            BlockStateProvider.simple(Blocks.WATER), BlockStateProvider.simple(Blocks.STONE)));
    private static final ConfiguredFeature<?, ?> NOTHING = new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE);
    private static final ConfiguredFeature<?, ?> TREE = new ConfiguredFeature<>(Feature.TREE,
            new TreeConfiguration.TreeConfigurationBuilder(BlockStateProvider.simple(Blocks.OAK_LOG),
                    new StraightTrunkPlacer(4, 2, 0), BlockStateProvider.simple(Blocks.OAK_LEAVES),
                    new BlobFoliagePlacer(ConstantInt.of(2), ConstantInt.of(0), 3), new TwoLayersFeatureSize(1, 0, 1)).build());

    @Test
    void withoutDungeonsNothingIsBlocked() {
        GuardIndex none = new GuardIndex(List.of());
        Random random = new Random(3);
        for (int i = 0; i < 10_000; i++) {
            BlockPos at = new BlockPos(random.nextInt(-30_000_000, 30_000_000), random.nextInt(-64, 320),
                    random.nextInt(-30_000_000, 30_000_000));
            assertFalse(DungeonFeatureGuard.blocks(none, LAKE, at), at.toString());
        }
        assertFalse(DungeonFeatureGuard.blocks(none, LAKE, BlockPos.ZERO));
    }

    @Test
    void outsideWorldgenNothingIsBlocked() {
        // No WorldGenRegion and no ring generator: a /place or another mod's level is never guarded.
        assertFalse(DungeonFeatureGuard.blocks(LAKE, null, null, INSIDE));
    }

    @Test
    void everyFeatureButATreeIsBlockedInAGuardedBox() {
        GuardIndex guard = new GuardIndex(List.of(new BoundingBox(0, 0, 0, 10, 20, 10)));
        assertTrue(DungeonFeatureGuard.blocks(guard, LAKE, INSIDE));
        assertTrue(DungeonFeatureGuard.blocks(guard, NOTHING, INSIDE));
        assertFalse(DungeonFeatureGuard.blocks(guard, TREE, INSIDE), "trees stay with TempleTreeClearance");
        assertFalse(DungeonFeatureGuard.blocks(guard, LAKE, INSIDE.east(6)));
        assertFalse(DungeonFeatureGuard.blocks(guard, LAKE, INSIDE.above(11)));
    }

    @Test
    void theIndexAnswersLikeTheBoxesAcrossChunkEdges() {
        List<BoundingBox> boxes = GuardVolumes.grown(GuardVolumes.of(SamplePlans.plan(Direction.WEST)),
                GuardVolumes.MARGIN, GuardVolumes.MARGIN_Y);
        GuardIndex guard = new GuardIndex(boxes);
        BoundingBox around = boxes.stream().reduce(GuardVolumes::union).orElseThrow().inflatedBy(20);
        Random random = new Random(11);
        for (int i = 0; i < 200_000; i++) {
            int x = random.nextInt(around.minX(), around.maxX() + 1);
            int y = random.nextInt(around.minY(), around.maxY() + 1);
            int z = random.nextInt(around.minZ(), around.maxZ() + 1);
            boolean expected = boxes.stream().anyMatch(b -> b.isInside(x, y, z));
            assertTrue(expected == guard.contains(x, y, z), x + " " + y + " " + z);
        }
    }

    @Test
    void theIndexIsBuiltAgainOnlyForANewListOfVolumes() {
        List<BoundingBox> one = List.of(new BoundingBox(0, 0, 0, 10, 20, 10));
        GuardIndex first = DungeonFeatureGuard.index(one);
        assertSame(first, DungeonFeatureGuard.index(one));
        // One more dungeon planned: DungeonPlans hands out a new list.
        List<BoundingBox> two = List.of(one.get(0), new BoundingBox(100, 0, 100, 110, 20, 110));
        GuardIndex second = DungeonFeatureGuard.index(two);
        assertNotSame(first, second);
        assertTrue(second.contains(105, 10, 105));
        assertFalse(first.contains(105, 10, 105));
        assertSame(second, DungeonFeatureGuard.index(two));
    }

    /**
     * The cost per feature (D3 §4 perf): four dungeons on four ring boundaries, features all over the world and right
     * round one dungeon. Prints the nanoseconds per call; fails only far above any realistic cost.
     */
    @Test
    void aFeatureAwayFromTheDungeonsCostsAFewNanoseconds() {
        List<BoundingBox> boxes = new ArrayList<>();
        int[][] sites = {{1500, 70, 0}, {0, 80, 3500}, {-6000, 60, 0}, {0, 75, -7800}};
        Direction[] facings = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};
        for (int i = 0; i < sites.length; i++) {
            DungeonPlan plan = SamplePlans.plan(facings[i]);
            DungeonPlan moved = new DungeonPlan(plan.version(), plan.kind(),
                    new WardenSite(new BlockPos(sites[i][0], sites[i][1], sites[i][2]),
                            facings[i]), plan.bounds(), plan.elements(), plan.sections(), plan.mechanisms(),
                    plan.encounters(), plan.regions(), plan.hearths(), plan.protect(), plan.catchVolumes(), plan.marks());
            boxes.addAll(GuardVolumes.of(moved));
        }
        List<BoundingBox> volumes = List.copyOf(boxes);
        int n = 1 << 20;
        BlockPos[] world = new BlockPos[n];
        BlockPos[] near = new BlockPos[n];
        Random random = new Random(5);
        for (int i = 0; i < n; i++) {
            world[i] = new BlockPos(random.nextInt(-9000, 9000), random.nextInt(-64, 200), random.nextInt(-9000, 9000));
            near[i] = new BlockPos(1500 + random.nextInt(-90, 90), random.nextInt(0, 90), random.nextInt(-90, 90));
        }
        double far = nanosPerCall(volumes, world);
        double close = nanosPerCall(volumes, near);
        System.out.printf("D3 guard: %.1f ns per feature across the world, %.1f ns round a dungeon (%d boxes)%n",
                far, close, boxes.size());
        assertTrue(far < 1000 && close < 1000, far + " " + close);
    }

    /** As the mixin asks: the index of the volumes (compared by identity), then the feature. */
    private static double nanosPerCall(List<BoundingBox> volumes, BlockPos[] at) {
        int hits = 0;
        for (int round = 0; round < 5; round++) {
            for (BlockPos pos : at) {
                hits += DungeonFeatureGuard.blocks(DungeonFeatureGuard.index(volumes), LAKE, pos) ? 1 : 0;
            }
        }
        long start = System.nanoTime();
        for (int round = 0; round < 10; round++) {
            for (BlockPos pos : at) {
                hits += DungeonFeatureGuard.blocks(DungeonFeatureGuard.index(volumes), LAKE, pos) ? 1 : 0;
            }
        }
        double nanos = (System.nanoTime() - start) / (10.0 * at.length);
        assertTrue(hits >= 0);
        return nanos;
    }
}
