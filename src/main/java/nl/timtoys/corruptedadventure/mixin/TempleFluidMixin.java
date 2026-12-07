package nl.timtoys.corruptedadventure.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import nl.timtoys.corruptedadventure.temple.TempleProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No fluid flows into a protected temple from outside it (a temple's own water and lava flow as usual); NeoForge 1.21.1
 * has no event for spreading fluids.
 */
@Mixin(FlowingFluid.class)
abstract class TempleFluidMixin {
    @Inject(method = "canSpreadTo", at = @At("HEAD"), cancellable = true)
    private void corruptedadventure$stayOutOfTemples(BlockGetter level, BlockPos fromPos, BlockState fromBlockState,
                                                     Direction direction, BlockPos toPos, BlockState toBlockState,
                                                     FluidState toFluidState, Fluid fluid,
                                                     CallbackInfoReturnable<Boolean> result) {
        if (level instanceof LevelAccessor accessor && TempleProtection.isProtected(accessor, toPos)
                && !TempleProtection.isProtected(accessor, fromPos)) {
            result.setReturnValue(false);
        }
    }
}
