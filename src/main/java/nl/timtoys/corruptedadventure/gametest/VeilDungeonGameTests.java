package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.monster.Zombie;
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
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.dungeon.encounter.EncounterSystem;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonBuilder;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSignals;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystem;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.anim.MechanismAnimator;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonSystem;
import nl.timtoys.corruptedadventure.entity.dungeon.Mistborn;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * De Onderkerk (D5) in a test world, high above the test area: built in a tank of water (dry inside, furnished), and its
 * runtime without the temple round it (lamps open the chapter house, the font's breath, the Veil Gate after a victory).
 * Every test has a batch of its own: the dungeon is far wider than the space between tests. Only the breath needs players
 * (mock ones, which a dedicated server's login sync refuses: run it in the game test server).
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VeilDungeonGameTests {
    private static final String BATCH = "dungeon_d5";
    private static final int HEIGHT = 110;
    private static final int TICKS = 200;
    private static final int FLAGS = Block.UPDATE_CLIENTS;

    private VeilDungeonGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_build", timeoutTicks = TICKS + 300)
    public static void theOnderkerkKeepsTheWaterOutAndIsFurnished(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WardenSite site = site(helper);
        DungeonPlan plan = plan(level, site);
        BoundingBox bounds = site.world(plan.bounds());
        BoundingBox tank = bounds.inflatedBy(1);
        int lid = site.origin().getY() - 1;
        for (BlockPos pos : BlockPos.betweenClosed(tank.minX(), tank.minY(), tank.minZ(), tank.maxX(), lid, tank.maxZ())) {
            boolean wall = pos.getX() == tank.minX() || pos.getX() == tank.maxX() || pos.getZ() == tank.minZ()
                    || pos.getZ() == tank.maxZ() || pos.getY() == tank.minY();
            level.setBlock(pos, wall ? Blocks.GLASS.defaultBlockState()
                    : pos.getY() == lid ? Blocks.STONE.defaultBlockState() : Blocks.WATER.defaultBlockState(), FLAGS);
        }
        TempleCanvas canvas = new TempleCanvas(level, site, plan.bounds(), bounds, level.getChunkSource().getGenerator(),
                level.getChunkSource().randomState());
        DungeonBuilder.build(plan, canvas, VeilDungeonBlueprint.INSTANCE.style());
        VeilDungeonBlueprint.INSTANCE.furnish(plan, canvas);
        List<BlockPos> open = open(plan);
        helper.assertTrue(open.size() > 10000, "open voxels: " + open.size());
        helper.assertTrue(level.getBlockState(site.world(VeilDungeonLayout.HEARTH)).is(ModDungeonBlocks.SEAL_HEARTH.get()),
                "the seal hearth in the gatehouse");
        helper.assertTrue(level.getBlockState(site.world(VeilDungeonLayout.LEVER)).is(Blocks.LEVER), "the portcullis lever");
        helper.assertTrue(level.getBlockState(site.world(VeilDungeonLayout.OSSUARY_CHEST)).is(Blocks.CHEST),
                "the chest in the ossuary");
        for (BlockPos lamp : VeilDungeonLayout.CRYPT_LAMPS) {
            helper.assertTrue(level.getBlockState(site.world(lamp)).getBlock() instanceof VeilLampBlock, "a lamp at " + lamp);
        }
        theCulvertLampMakesItsBrotherFast(helper, level, site);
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
     * The lesson in the culvert (31 A6), in the dungeon as built: the lamp stands in its niche on the landing, and the
     * spot where the one brother rises is in a burning lamp's circle only while this lamp burns.
     */
    private static void theCulvertLampMakesItsBrotherFast(GameTestHelper helper, ServerLevel level, WardenSite site) {
        BlockPos lamp = site.world(VeilDungeonLayout.CULVERT_LAMP);
        BlockState off = level.getBlockState(lamp);
        helper.assertTrue(off.getBlock() instanceof VeilLampBlock && !VeilLampBlock.isLit(off), "the culvert's lamp, unlit: " + off);
        BlockPos front = site.world(VeilDungeonLayout.CULVERT_LAMP.south());
        helper.assertTrue(level.getBlockState(front).getCollisionShape(level, front).isEmpty(), "the niche opens on the landing");
        Vec3 brother = Vec3.atBottomCenterOf(site.world(VeilDungeonLayout.CULVERT_BROTHER));
        helper.assertFalse(Mistborn.inLight(level, brother), "mist while the lamp is out");
        level.setBlock(lamp, off.setValue(VeilLampBlock.PHASE, VeilLampBlock.Phase.LIT), FLAGS);
        helper.assertTrue(Mistborn.inLight(level, brother), "fast in the lamp's light");
        level.setBlock(lamp, off, FLAGS);
        helper.assertFalse(Mistborn.inLight(level, brother), "mist again once it is out");
    }

    /** Without a player near: the lamps speak to the dungeon by their signal, flags apply the mechanisms at once. */
    @GameTest(template = "gametest/empty", batch = BATCH, timeoutTicks = 300)
    public static void twoLampsAtOnceOpenTheChapterHouseForGood(GameTestHelper helper) {
        Onderkerk o = Onderkerk.create(helper, "lamps");
        List<BlockPos> lamps = VeilDungeonLayout.CRYPT_LAMPS.stream().map(o::world).toList();
        for (BlockPos lamp : lamps) {
            o.place(lamp, ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState());
        }
        MechanismSpec door = o.spec("kapitteldeur");
        o.fill(door.box(), Blocks.POLISHED_DEEPSLATE.defaultBlockState());
        helper.startSequence()
                .thenExecute(() -> o.light(lamps.get(0)))
                .thenIdle(5)
                .thenExecute(() -> {
                    helper.assertTrue(o.dungeon().flag("lamp.crypt_0"), "the lamp's flag");
                    helper.assertFalse(o.dungeon().flag(VeilDungeonBlueprint.KAPITTEL_OPEN), "one lamp is not enough");
                    helper.assertTrue(o.all(door, s -> s.is(Blocks.POLISHED_DEEPSLATE)), "the door stays shut");
                })
                .thenExecute(() -> o.light(lamps.get(1)))
                .thenWaitUntil(() -> helper.assertTrue(o.dungeon().isPermanent(VeilDungeonBlueprint.KAPITTEL_OPEN),
                        "two at once open it for good"))
                .thenWaitUntil(() -> helper.assertTrue(o.all(door, BlockState::isAir), "the door is open"))
                .thenExecute(() -> {
                    helper.assertValueEqual(o.dungeon().value(VeilDungeonSystem.FOG + "onderkerk"), VeilDungeonSystem.THINNING * 2 / 5,
                            "two of the five lamps in the crypt burn");
                    o.done();
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_breath", timeoutTicks = 800)
    public static void theFontsBreathBlindsOnTheFloorButNotOnAPlatform(GameTestHelper helper) {
        Onderkerk o = Onderkerk.create(helper, "breath");
        BlockPos platform = VeilDungeonLayout.FONT_PLATFORMS.get(0);
        ServerPlayer low = o.player(new BlockPos(VeilDungeonLayout.FONT_X + 7, VeilDungeonLayout.FONT_FLOOR + 1,
                VeilDungeonLayout.FONT_Z));
        ServerPlayer high = o.player(new BlockPos(platform.getX(), VeilDungeonLayout.FONT_FLOOR
                + VeilDungeonLayout.PLATFORM_HEIGHT + 1, platform.getZ()));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(low.hasEffect(MobEffects.BLINDNESS), "blind on the floor"))
                .thenExecute(() -> {
                    helper.assertTrue(low.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "slow on the floor");
                    helper.assertFalse(high.hasEffect(MobEffects.BLINDNESS), "not on the platform");
                    helper.assertValueEqual(low.getHealth(), low.getMaxHealth(), "no damage");
                    o.done(low, high);
                })
                .thenSucceed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH + "_gate", timeoutTicks = 300)
    public static void theVeilGateOpensOnlyAfterAVictoryWhileTheArenaSleeps(GameTestHelper helper) {
        Onderkerk o = Onderkerk.create(helper, "gate");
        MechanismSpec gate = o.spec("sluierpoort");
        o.fill(gate.box(), Blocks.IRON_BARS.defaultBlockState());
        helper.startSequence()
                .thenExecute(() -> o.dungeon().setFlag("arena.won", true, true))
                .thenIdle(40)
                .thenExecute(() -> helper.assertTrue(o.all(gate, s -> s.is(Blocks.IRON_BARS)),
                        "held while the arena is not asleep"))
                .thenExecute(() -> o.dungeon().setFlag("arena.idle", true, false))
                .thenWaitUntil(() -> helper.assertTrue(o.all(gate, BlockState::isAir), "open once the arena sleeps"))
                .thenExecute(() -> o.done())
                .thenSucceed();
    }

    /**
     * D8: the other streams on the Onderkerk's own specs. With a player near (in the gully, in no trigger) the statue
     * brother (D7) stands in the tower's niche; the Lanternbearer's fall opens the mist gate, dissolving (D4b), and his
     * light flies home to the middle pillar (D5).
     */
    @GameTest(template = "gametest/empty", batch = BATCH + "_coupled", timeoutTicks = 600)
    public static void theStatueWaitsInItsNicheAndTheLanternbearersFallOpensTheMistGate(GameTestHelper helper) {
        Onderkerk o = Onderkerk.create(helper, "coupled", new EncounterSystem());
        ServerLevel level = o.level();
        BlockPos niche = o.world(VeilDungeonLayout.TOWER_NICHE);
        o.place(niche.below(), Blocks.STONE.defaultBlockState());
        MechanismSpec mist = o.spec("mistpoort");
        o.fill(mist.box(), ModDungeonBlocks.VEIL_MIST_BARRIER.get().defaultBlockState());
        AABB mistBox = AABB.of(o.site().world(mist.box())).inflate(2.0);
        BlockPos home = o.world(VeilDungeonLayout.MIDDLE_LAMP);
        ServerPlayer watcher = o.player(new BlockPos(4, 1, VeilDungeonLayout.MOUTH_Z - 4));
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertFalse(level.getEntitiesOfClass(Zombie.class, new AABB(niche).inflate(1.5))
                        .isEmpty(), "the statue brother in the tower's niche"))
                .thenExecute(() -> o.dungeon().setFlag(VeilDungeonBlueprint.MINIBOSS_DEAD, true, true))
                .thenWaitUntil(() -> helper.assertTrue(o.all(mist, BlockState::isAir), "the mist gate opens"))
                .thenExecute(() -> helper.assertFalse(level.getEntitiesOfClass(Display.BlockDisplay.class, mistBox,
                        d -> d.getTags().contains(MechanismAnimator.DISPLAY_TAG)).isEmpty(), "and dissolves visibly"))
                .thenWaitUntil(() -> helper.assertTrue(level.getEntitiesOfClass(Display.BlockDisplay.class, mistBox,
                        d -> d.getTags().contains(MechanismAnimator.DISPLAY_TAG)).isEmpty(), "the displays are gone"))
                .thenWaitUntil(() -> {
                    BlockState lamp = level.getBlockState(home);
                    helper.assertTrue(lamp.getBlock() instanceof VeilLampBlock
                            && lamp.getValue(VeilLampBlock.PHASE) == VeilLampBlock.Phase.FIXED, "his light on the middle pillar");
                })
                .thenExecute(() -> {
                    level.getEntitiesOfClass(Zombie.class, new AABB(niche).inflate(1.5)).forEach(Zombie::discard);
                    o.done(watcher);
                })
                .thenSucceed();
    }

    // ------------------------------------------------------------------ helpers

    private static WardenSite site(GameTestHelper helper) {
        return new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
    }

    private static DungeonPlan plan(ServerLevel level, WardenSite site) {
        return VeilDungeonBlueprint.INSTANCE.embed(new DungeonSite(WardenKind.VEIL, site, Map.of()), FLAT, level.getSeed());
    }

    /** Level, dry ground at the cloister's floor. */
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

    /**
     * The dungeon's runtime on its plan, without the building: only the blocks a test puts down and what the mechanisms
     * put in their boxes, all cleared again by {@link #done}. Its chunks are forced while it runs.
     */
    private record Onderkerk(GameTestHelper helper, ServerLevel level, String id, WardenSite site, DungeonPlan plan,
                             List<BlockPos> placed) {
        static Onderkerk create(GameTestHelper helper, String name, DungeonSystem... others) {
            ServerLevel level = helper.getLevel();
            WardenSite site = VeilDungeonGameTests.site(helper);
            DungeonPlan plan = VeilDungeonGameTests.plan(level, site);
            String id = "gametest_d5_" + name;
            force(level, site.world(plan.bounds()), true);
            List<DungeonSystem> systems = new ArrayList<>(List.of(new VeilDungeonSystem()));
            systems.addAll(List.of(others));
            Dungeons.of(level).add(id, plan, null, systems);
            return new Onderkerk(helper, level, id, site, plan, new ArrayList<>());
        }

        private static void force(ServerLevel level, BoundingBox box, boolean forced) {
            for (int cx = SectionPos.blockToSectionCoord(box.minX()); cx <= SectionPos.blockToSectionCoord(box.maxX()); cx++) {
                for (int cz = SectionPos.blockToSectionCoord(box.minZ()); cz <= SectionPos.blockToSectionCoord(box.maxZ()); cz++) {
                    level.setChunkForced(cx, cz, forced);
                }
            }
        }

        DungeonInstance dungeon() {
            return Dungeons.of(level).find(id);
        }

        BlockPos world(BlockPos local) {
            return site.world(local);
        }

        MechanismSpec spec(String mechanism) {
            return plan.mechanisms().stream().filter(m -> m.id().equals(mechanism)).findFirst().orElseThrow();
        }

        void place(BlockPos pos, BlockState state) {
            level.setBlock(pos, state, Block.UPDATE_ALL);
            placed.add(pos.immutable());
        }

        void fill(BoundingBox local, BlockState state) {
            BoundingBox box = site.world(local);
            BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                    .forEach(pos -> place(pos, state));
        }

        /** As a click does it: the lamp burns and tells the dungeon. */
        void light(BlockPos lamp) {
            level.setBlock(lamp, level.getBlockState(lamp).setValue(VeilLampBlock.PHASE, VeilLampBlock.Phase.LIT),
                    Block.UPDATE_ALL);
            DungeonSignals.fire(level, lamp, VeilLampBlock.SIGNAL, null);
        }

        boolean all(MechanismSpec spec, Predicate<BlockState> test) {
            BoundingBox box = site.world(spec.box());
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (!test.test(level.getBlockState(pos))) {
                    return false;
                }
            }
            return true;
        }

        /** A survival player standing still on a stone block at a local position (its feet). */
        ServerPlayer player(BlockPos feet) {
            place(world(feet.below()), Blocks.STONE.defaultBlockState());
            ServerPlayer player = GameTestPlayers.survival(helper);
            Vec3 at = Vec3.atBottomCenterOf(world(feet));
            player.teleportTo(at.x, at.y, at.z);
            player.setDeltaMovement(Vec3.ZERO);
            return player;
        }

        void done(ServerPlayer... players) {
            Dungeons.of(level).remove(id);
            for (ServerPlayer player : players) {
                GameTestPlayers.remove(helper, player);
            }
            for (MechanismSpec spec : plan.mechanisms()) {
                BoundingBox box = site.world(spec.box());
                BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())
                        .forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS));
            }
            for (BlockPos pos : placed) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), FLAGS);
            }
            force(level, site.world(plan.bounds()), false);
        }
    }
}
