package nl.timtoys.corruptedadventure.client.entity.warden.motion;

/**
 * The flinch of a hit (MOTION MB-11): the torso and head lean a few degrees away from the one who hit, over the hurt
 * time, on top of whatever the clip does. It never breaks off an attack; only scripted staggers do that.
 */
final class Flinch {
    /** Degrees the first flinch bone leans at most; the bones after it lean {@link #FOLLOW} of that. */
    static final float DEGREES = 3.0F;
    static final float FOLLOW = 0.6F;
    /** Share of the hurt time it takes to lean out; the rest it eases back. */
    private static final float RISE = 0.2F;

    private Flinch() {
    }

    /**
     * 0..1 over the hurt time: up quickly, then back slowly.
     *
     * @param hurtTime     the entity's hurt time (counts down to 0)
     * @param hurtDuration the hurt time a hit starts at
     */
    static float envelope(int hurtTime, int hurtDuration, float partialTick) {
        if (hurtTime <= 0 || hurtDuration <= 0) {
            return 0.0F;
        }
        float progress = Math.clamp((hurtDuration - hurtTime + partialTick) / hurtDuration, 0.0F, 1.0F);
        if (progress < RISE) {
            return (float) Math.sin(progress / RISE * Math.PI / 2.0);
        }
        return (float) (0.5 * (1.0 + Math.cos(Math.PI * (progress - RISE) / (1.0F - RISE))));
    }

    /**
     * The lean for a bone standing up, round model x and z in degrees, away from a hit that came from
     * {@code (towardX, towardZ)} (model space, a unit vector from the warden to the one who hit).
     */
    static float[] lean(float towardX, float towardZ, float degrees) {
        // The top goes to -toward: back (+z) is a positive x rotation, left (-x) a positive z rotation.
        return new float[]{-towardZ * degrees, towardX * degrees};
    }
}
