package nl.timtoys.corruptedadventure.block.dungeon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModParticleTypes;

/**
 * The veil mist ({@code veil_mist_barrier}), the mist gate of the Onderkerk: a full, see-through barrier that a
 * mechanism swaps for air (D4/D5). Glass-like (no faces between two mist blocks, no shadow, skylight passes), no light,
 * no harm; unbreakable in survival and without a drop ({@code ModDungeonBlocks}).
 */
public final class MistBarrierBlock extends TransparentBlock {
    public static final MapCodec<MistBarrierBlock> CODEC = simpleCodec(MistBarrierBlock::new);
    /** Outward speed of the mist, blocks per tick. */
    private static final double FLOW = 0.02;

    public MistBarrierBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<MistBarrierBlock> codec() {
        return CODEC;
    }

    /**
     * White mist streaming out of each open side of the gate (not into a neighbouring mist block or a wall). Vanilla calls
     * this only on the client, for blocks near the player, about twice a second per block.
     */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos next = pos.relative(side);
            BlockState neighbour = level.getBlockState(next);
            if (neighbour.is(this) || neighbour.isCollisionShapeFullBlock(level, next)) {
                continue;
            }
            for (int i = 0; i < 2; i++) {
                double across = random.nextDouble() - 0.5;
                double x = pos.getX() + 0.5 + side.getStepX() * 0.55 + side.getStepZ() * across;
                double y = pos.getY() + random.nextDouble();
                double z = pos.getZ() + 0.5 + side.getStepZ() * 0.55 + side.getStepX() * across;
                double speed = FLOW * (0.5 + random.nextDouble());
                level.addParticle(ModParticleTypes.WATERFALL_MIST.get(), x, y, z,
                        side.getStepX() * speed, -0.004, side.getStepZ() * speed);
            }
        }
    }
}
