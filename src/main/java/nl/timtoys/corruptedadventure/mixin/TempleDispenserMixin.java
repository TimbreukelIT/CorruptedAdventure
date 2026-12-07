package nl.timtoys.corruptedadventure.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.temple.TempleProtection;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A dispenser outside a temple cannot empty a bucket or light a fire inside it; no event fires for what a dispenser
 * does. One inside the temple works as usual.
 */
@Mixin(DispenserBlock.class)
abstract class TempleDispenserMixin {
    @Inject(method = "dispenseFrom", at = @At("HEAD"), cancellable = true)
    private void corruptedadventure$keepOutOfTemples(ServerLevel level, BlockState state, BlockPos pos, CallbackInfo ci) {
        if (TempleProtection.isProtected(level, pos.relative(state.getValue(DispenserBlock.FACING)))
                && !TempleProtection.isProtected(level, pos)) {
            ci.cancel();
        }
    }
}
