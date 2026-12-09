package nl.timtoys.corruptedadventure.block.dungeon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSignals;

/**
 * The seal hearth (decision 33): a low brazier with a soul crystal flame, the checkpoint of a seal dungeon. It keeps no
 * state of its own: a right-click reports {@value #SIGNAL} to the dungeon runtime, which owns the checkpoint (D4).
 * Unbreakable in survival and without a drop ({@code ModDungeonBlocks}).
 */
public final class SealHearthBlock extends Block {
    public static final String SIGNAL = "hearth";
    public static final MapCodec<SealHearthBlock> CODEC = simpleCodec(SealHearthBlock::new);
    /** A low brazier, 12 × 8 × 12 pixels (D5c models it). */
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 8.0, 14.0);

    public SealHearthBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<SealHearthBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel server) {
            DungeonSignals.fire(server, pos, SIGNAL, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /**
     * The blue-white flame over the bowl. Vanilla calls this only on the client, for blocks near the player, about twice
     * a second per block, so each call sends up a few flames.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.55;
        double z = pos.getZ() + 0.5;
        int flames = 2 + random.nextInt(3);
        for (int i = 0; i < flames; i++) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + (random.nextDouble() - 0.5) * 0.4, y,
                    z + (random.nextDouble() - 0.5) * 0.4, 0.0, 0.01 + random.nextDouble() * 0.02, 0.0);
        }
        if (random.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.SOUL, x, y + 0.2, z, 0.0, 0.02, 0.0);
        }
    }
}
