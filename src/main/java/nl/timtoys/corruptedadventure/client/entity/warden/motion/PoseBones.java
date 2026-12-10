package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;

/** The bones of one warden's model for one frame, as {@link WardenPose} needs them. */
interface PoseBones {
    /** The bone by name, null if the geo has none. */
    @Nullable
    GeoBone bone(String name);

    /**
     * The weight 0..1 of a controller bone ({@code position x} in the clip); 1 when the geo has no such bone or the
     * clips playing now do not key it.
     */
    float control(String name);

    /** The bones without a parent. */
    Iterable<GeoBone> roots();
}
