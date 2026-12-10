package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import org.jetbrains.annotations.Nullable;

/**
 * The flooded floor of phase 3: slick as ice for the fighters, but the warden's weight grips it (MOTION §3 M3, m3 P7),
 * so he walks and plants his feet as anywhere else while they slide. Friction is read on both sides, so the client's
 * prediction agrees.
 */
public final class WetBasaltBlock extends Block {
    /** A warden's grip: vanilla's ordinary floor. */
    private static final float WARDEN_FRICTION = 0.6F;

    public WetBasaltBlock(Properties properties) {
        super(properties);
    }

    @Override
    public float getFriction(BlockState state, LevelReader level, BlockPos pos, @Nullable Entity entity) {
        return entity instanceof SealWarden ? WARDEN_FRICTION : super.getFriction(state, level, pos, entity);
    }
}
