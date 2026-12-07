package nl.timtoys.corruptedadventure.entity.warden;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;

/**
 * A seal pedestal: takes one key material of its temple's warden while it sleeps (all four wake it) and is touched
 * during the fight. Which warden and which of the four follows from where it stands ({@code TempleLayout.pedestals}).
 * A temple may register its own subclass for its own look.
 */
public class SealPedestalBlock extends Block {
    public static final BooleanProperty FILLED = BooleanProperty.create("filled");
    private static final VoxelShape SHAPE = Shapes.or(
            Block.box(1.0, 0.0, 1.0, 15.0, 3.0, 15.0),
            Block.box(4.0, 3.0, 4.0, 12.0, 11.0, 12.0),
            Block.box(2.0, 11.0, 2.0, 14.0, 14.0, 14.0));
    public static final MapCodec<SealPedestalBlock> CODEC = simpleCodec(SealPedestalBlock::new);

    public SealPedestalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FILLED, false));
    }

    @Override
    protected MapCodec<? extends SealPedestalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FILLED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // Always consumed: a key that is a block (ice, glass) is never placed against the pedestal.
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            use(serverLevel, serverPlayer, pos, stack);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel serverLevel && player instanceof ServerPlayer serverPlayer) {
            use(serverLevel, serverPlayer, pos, ItemStack.EMPTY);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    private static void use(ServerLevel level, ServerPlayer player, BlockPos pos, ItemStack stack) {
        WardenArena arena = WardenArenas.of(level).withPedestal(pos);
        if (arena == null) {
            return;
        }
        int index = arena.pedestalAt(pos);
        if (!arena.isIdle()) {
            arena.touch(level, player, index);
        } else if (stack.is(arena.kind().keyItem())) {
            arena.offer(level, player, index, stack);
        } else if ((arena.filledPedestals() & 1 << index) == 0) {
            player.displayClientMessage(Component.translatable("message.corruptedadventure.warden.needs_key",
                    new ItemStack(arena.kind().keyItem()).getHoverName()), true);
        }
    }
}
