package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * How the client draws a region whose {@code fog} names this profile.
 *
 * @param area        true: a region the camera is "in" (fog and sound; the smallest such box round the camera wins);
 *                    false: only an emitter of mist ({@link Mist#SEEP}, {@link Mist#PLUME}), never counted for fog
 * @param fog         whether it brings the far plane in ({@link FogMath})
 * @param farFactor   factor on the far plane of {@link FogMath#far}: 1 = the sight is the sight, more = only a haze
 * @param nearShare   near plane as a share of the far plane: small = mist round you, large = a haze in the distance
 * @param colourShare how far the fog colour goes towards the mist's
 * @param ambient     loop when the region names none; null for silence
 * @param drips       distant drips now and then
 * @param mist        the particles it makes
 */
record FogProfile(String id, boolean area, boolean fog, float farFactor, float nearShare, float colourShare,
                  @Nullable ResourceLocation ambient, float ambientVolume, float ambientPitch, boolean drips, Mist mist) {

    enum Mist {
        NONE,
        /** Slow, faint wisps hanging round the camera. */
        WISPS,
        /** A knee-high layer on the ground round the camera, flowing away from the nearest seep. */
        KNEE,
        /** Mist that flows out under the closed blocks of the box (a portcullis), stops when the box is open. */
        SEEP,
        /** A column rising from the bottom of the box to its top, seen from afar. */
        PLUME
    }
}
