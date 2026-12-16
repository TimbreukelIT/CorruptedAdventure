package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.block.dungeon.DungeonLootTables;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock.Phase;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;
import nl.timtoys.corruptedadventure.registry.ModTags;

import java.util.List;
import java.util.Set;

/**
 * The dungeon blocks (D5b): the veil lamp's timer (by hand and on the real clock), a fixed lamp, the veil mist stopping
 * a player, the blocks unbreakable in survival and without drops, the ossuary loot and the light source tag. The
 * signals go to {@code DungeonSignals}, a no-op until the runtime (D4); here they only must not fail. Run like
 * {@link TierGatingGameTests}.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DungeonBlockGameTests {
    private static final String BATCH = "dungeon_d5b";
    private static final BlockPos LAMP = new BlockPos(4, 1, 4);

    private DungeonBlockGameTests() {
    }

    @GameTest(template = "gametest/hollow_arena", batch = BATCH)
    public static void aVeilLampBurnsThenFlickersThenGoesOut(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LAMP);
        helper.setBlock(LAMP, ModDungeonBlocks.VEIL_LAMP.get());
        helper.assertValueEqual(light(level, pos), 2, "off: the cage's glow");

        ServerPlayer player = GameTestPlayers.survival(helper);
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
            helper.useBlock(LAMP, player);
        } finally {
            GameTestPlayers.remove(helper, player);
        }
        helper.assertValueEqual(phase(level, pos), Phase.LIT, "lit by the hand, torch or not");
        helper.assertValueEqual(light(level, pos), 12, "lit light");
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(pos, ModDungeonBlocks.VEIL_LAMP.get()), "the timer runs");
        helper.assertBlockNotPresent(Blocks.TORCH, LAMP.above());
        helper.assertBlockNotPresent(Blocks.WALL_TORCH, LAMP.north());

        // The timer's steps by hand: six flicker steps, dim first, then out.
        int[] lights = {6, 12, 6, 12, 6, 12, 2};
        for (int step = 0; step < lights.length; step++) {
            BlockState state = level.getBlockState(pos);
            state.tick(level, pos, level.getRandom());
            helper.assertValueEqual(light(level, pos), lights[step], "light after step " + (step + 1));
            helper.assertTrue(VeilLampBlock.isLit(level.getBlockState(pos)) == (step < lights.length - 1), "lit until the last step");
        }
        helper.assertValueEqual(phase(level, pos), Phase.OFF, "out");
        helper.succeed();
    }

    /**
     * The lamp's clock is a scheduled tick, and a chunk runs none until its entities are read from disk. A test starts
     * without waiting for that, so a lamp lit at once could burn longer than its 20 game ticks: the read takes wall
     * time, and a server catching up runs 20 ticks in a few milliseconds. Hence the wait before the lamp is lit. The
     * timeout covers the longest such run (some 340 ticks: every 15 s of ticks the server drops a backlog over 2 s)
     * and the 80 ticks of the lamp.
     */
    @GameTest(template = "gametest/hollow_arena", batch = BATCH, timeoutTicks = 600)
    public static void aVeilLampGoesOutOnItsOwnClock(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LAMP);
        helper.setBlock(LAMP, ModDungeonBlocks.VEIL_LAMP.get());
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertTrue(runsScheduledTicks(level, pos), "the chunk runs scheduled ticks"))
                .thenExecute(() -> {
                    int litSeconds = ServerConfig.DUNGEON_BLOCKS.veilLampLitSeconds.get();
                    ServerConfig.DUNGEON_BLOCKS.veilLampLitSeconds.set(1);
                    try {
                        helper.useBlock(LAMP, helper.makeMockPlayer(GameType.SURVIVAL));
                    } finally {
                        // The timer is taken when it starts; the flicker steps use the normal length.
                        ServerConfig.DUNGEON_BLOCKS.veilLampLitSeconds.set(litSeconds);
                    }
                    helper.assertValueEqual(phase(level, pos), Phase.LIT, "lit");
                })
                .thenExecuteAfter(19, () -> helper.assertValueEqual(phase(level, pos), Phase.LIT, "burns its whole second"))
                .thenExecuteAfter(2, () -> helper.assertTrue(phase(level, pos).flickering(), "flickers after a second"))
                .thenWaitUntil(() -> helper.assertValueEqual(phase(level, pos), Phase.OFF, "goes out"))
                .thenSucceed();
    }

    @GameTest(template = "gametest/hollow_arena", batch = BATCH)
    public static void lightingAgainRestartsTheTimer(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LAMP);
        helper.setBlock(LAMP, ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState().setValue(VeilLampBlock.PHASE, Phase.FLICKER_3));
        helper.assertTrue(level.getBlockTicks().hasScheduledTick(pos, ModDungeonBlocks.VEIL_LAMP.get()),
                "a lamp set flickering starts its own timer");
        helper.useBlock(LAMP, helper.makeMockPlayer(GameType.SURVIVAL));
        helper.assertValueEqual(phase(level, pos), Phase.LIT, "lit again");
        helper.startSequence()
                .thenExecuteAfter(40, () -> helper.assertValueEqual(phase(level, pos), Phase.LIT,
                        "the old flicker step was dropped: still lit two seconds on"))
                .thenSucceed();
    }

    @GameTest(template = "gametest/hollow_arena", batch = BATCH)
    public static void aFixedVeilLampStaysLit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(LAMP);
        helper.setBlock(LAMP, ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState().setValue(VeilLampBlock.PHASE, Phase.FIXED));
        helper.assertFalse(level.getBlockTicks().hasScheduledTick(pos, ModDungeonBlocks.VEIL_LAMP.get()), "no timer");
        level.getBlockState(pos).tick(level, pos, level.getRandom());
        helper.useBlock(LAMP, helper.makeMockPlayer(GameType.SURVIVAL));
        helper.assertValueEqual(phase(level, pos), Phase.FIXED, "fixed ignores ticks and clicks");
        helper.assertValueEqual(light(level, pos), 12, "fixed light");
        helper.assertTrue(VeilLampBlock.isLit(level.getBlockState(pos)), "counts as lit");
        helper.succeed();
    }

    @GameTest(template = "gametest/hollow_arena", batch = BATCH)
    public static void theVeilMistStopsAPlayer(GameTestHelper helper) {
        for (int x = 0; x < 5; x++) {
            helper.setBlock(x, 0, 4, Blocks.STONE);
        }
        helper.setBlock(3, 1, 4, ModDungeonBlocks.VEIL_MIST_BARRIER.get());
        helper.setBlock(3, 2, 4, ModDungeonBlocks.VEIL_MIST_BARRIER.get());
        ServerPlayer player = GameTestPlayers.survival(helper);
        try {
            Vec3 start = helper.absoluteVec(new Vec3(1.5, 1.0, 4.5));
            player.moveTo(start.x, start.y, start.z, -90.0F, 0.0F);
            player.move(MoverType.SELF, new Vec3(3.0, 0.0, 0.0));
            double wall = helper.absoluteVec(new Vec3(3.0, 0.0, 0.0)).x;
            helper.assertTrue(player.getX() < wall, "held at the mist: " + player.getX() + " against " + wall);
            helper.assertTrue(player.getX() > start.x + 1.0, "walked up to it");
            helper.assertFalse(player.isInWall(), "no suffocation next to it");
        } finally {
            GameTestPlayers.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "gametest/hollow_arena", batch = BATCH)
    public static void theDungeonBlocksAreUnbreakableAndDropNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        List<Block> blocks = List.of(ModDungeonBlocks.SEAL_HEARTH.get(), ModDungeonBlocks.VEIL_LAMP.get(),
                ModDungeonBlocks.VEIL_MIST_BARRIER.get());
        ServerPlayer player = GameTestPlayers.survival(helper);
        try {
            for (int i = 0; i < blocks.size(); i++) {
                BlockPos local = new BlockPos(2 + 2 * i, 1, 2);
                BlockPos pos = helper.absolutePos(local);
                helper.setBlock(local, blocks.get(i));
                BlockState state = level.getBlockState(pos);
                String name = blocks.get(i).getDescriptionId();
                helper.assertTrue(state.getDestroySpeed(level, pos) < 0.0F, name + " unbreakable");
                helper.assertValueEqual(state.getDestroyProgress(player, level, pos), 0.0F, name + " no progress in survival");
                helper.assertTrue(Block.getDrops(state, level, pos, null, player, ItemStack.EMPTY).isEmpty(), name + " no drops");
            }
            helper.assertValueEqual(light(level, helper.absolutePos(new BlockPos(2, 1, 2))), 12, "the hearth's light");
            helper.assertValueEqual(light(level, helper.absolutePos(new BlockPos(6, 1, 2))), 0, "the mist gives no light");
            helper.useBlock(new BlockPos(2, 1, 2), player);

            player.setGameMode(GameType.CREATIVE);
            for (int i = 0; i < blocks.size(); i++) {
                BlockPos pos = helper.absolutePos(new BlockPos(2 + 2 * i, 1, 2));
                helper.assertTrue(player.gameMode.destroyBlock(pos), "creative breaks " + blocks.get(i).getDescriptionId());
            }
            List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BlockPos.ZERO)).inflate(9.0));
            helper.assertTrue(drops.isEmpty(), "nothing dropped: " + drops);
        } finally {
            GameTestPlayers.remove(helper, player);
        }
        helper.succeed();
    }

    @GameTest(template = "gametest/empty", batch = BATCH)
    public static void theOssuaryHoldsConsumablesAndTorchesMayBePlaced(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, helper.absoluteVec(Vec3.ZERO)).create(LootContextParamSets.CHEST);
        Set<Item> allowed = Set.of(Items.TORCH, Items.BREAD, Items.ARROW);
        for (int roll = 0; roll < 10; roll++) {
            List<ItemStack> loot = level.getServer().reloadableRegistries().getLootTable(DungeonLootTables.VEIL_OSSUARY)
                    .getRandomItems(params);
            helper.assertFalse(loot.isEmpty(), "the ossuary chest is never empty");
            loot.forEach(stack -> helper.assertTrue(allowed.contains(stack.getItem()), "placeholder consumable: " + stack));
        }
        for (Block light : List.of(Blocks.LANTERN, Blocks.SOUL_LANTERN)) {
            helper.assertTrue(light.defaultBlockState().is(ModTags.Blocks.DUNGEON_LIGHT_SOURCES), light + " may be placed");
        }
        // Only hanging lanterns (2026-12-10): nothing that stands on the floor, nothing to stack.
        for (Block light : List.of(Blocks.TORCH, Blocks.WALL_TORCH, Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH, Blocks.CANDLE)) {
            helper.assertFalse(light.defaultBlockState().is(ModTags.Blocks.DUNGEON_LIGHT_SOURCES), light + ": not");
        }
        helper.succeed();
    }

    /** What {@code ServerLevel} asks of a chunk before it runs the block ticks scheduled in it. */
    private static boolean runsScheduledTicks(ServerLevel level, BlockPos pos) {
        long chunk = ChunkPos.asLong(pos);
        return level.areEntitiesLoaded(chunk) && level.getChunkSource().isPositionTicking(chunk);
    }

    private static Phase phase(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getValue(VeilLampBlock.PHASE);
    }

    private static int light(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getLightEmission();
    }
}
