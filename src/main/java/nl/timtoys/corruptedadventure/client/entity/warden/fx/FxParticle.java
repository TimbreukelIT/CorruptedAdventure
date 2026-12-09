package nl.timtoys.corruptedadventure.client.entity.warden.fx;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The effect of a particle keyframe in a warden clip: {@code <particle id>} or {@code <particle id>|<count>}, for
 * instance {@code minecraft:flash} at the eyes or {@code minecraft:flame|6} at a locator in the sword. Only particle
 * types without options can be named; the count is capped at {@link #MAX_COUNT}.
 */
record FxParticle(ResourceLocation id, int count) {
    static final int MAX_COUNT = 32;

    /** The effect parsed, or null when it names no valid id. */
    @Nullable
    static FxParticle parse(@Nullable String effect) {
        if (effect == null || effect.isBlank()) {
            return null;
        }
        String[] parts = effect.split("\\|");
        ResourceLocation id = ResourceLocation.tryParse(parts[0].strip());
        if (id == null) {
            return null;
        }
        int count = 1;
        if (parts.length > 1) {
            try {
                count = Integer.parseInt(parts[1].strip());
            } catch (NumberFormatException e) {
                count = 1;
            }
        }
        return new FxParticle(id, Mth.clamp(count, 1, MAX_COUNT));
    }
}
