package nl.timtoys.corruptedadventure.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import nl.timtoys.corruptedadventure.temple.TempleTreeClearance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No tree grows at a seal warden temple during worldgen: the temple would cut it in half. A mixin, because trees come
 * from many placed features (vanilla's too) and all of them pass here.
 */
@Mixin(ConfiguredFeature.class)
abstract class TempleTreeMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void corruptedadventure$noTreesAtTemples(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
            BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (level instanceof WorldGenRegion
                && TempleTreeClearance.blocks((ConfiguredFeature<?, ?>) (Object) this, level, generator, pos)) {
            cir.setReturnValue(false);
        }
    }
}
