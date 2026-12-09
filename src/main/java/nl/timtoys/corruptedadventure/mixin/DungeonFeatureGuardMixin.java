package nl.timtoys.corruptedadventure.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import nl.timtoys.corruptedadventure.worldgen.dungeon.DungeonFeatureGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No worldgen feature starts in or near a dungeon's underground ({@link DungeonFeatureGuard}). A mixin, because every
 * placed feature (vanilla's too) passes here.
 */
@Mixin(ConfiguredFeature.class)
abstract class DungeonFeatureGuardMixin {
    @Inject(method = "place", at = @At("HEAD"), cancellable = true)
    private void corruptedadventure$noFeaturesInDungeons(WorldGenLevel level, ChunkGenerator generator, RandomSource random,
            BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        if (DungeonFeatureGuard.blocks((ConfiguredFeature<?, ?>) (Object) this, level, generator, pos)) {
            cir.setReturnValue(false);
        }
    }
}
