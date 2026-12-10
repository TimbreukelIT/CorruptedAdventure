package nl.timtoys.corruptedadventure.client.dungeon;

/**
 * The numbers of the dungeon fog, without any client class so they can be unit tested. A region's {@code density}
 * (0–1, from the plan) sets its sight: {@code 20 × (1 − density)} blocks, at least 2, so 0.2 → 16 (culvert), 0.5 → 10
 * (crypt), 0.8 → 4 (mist font). The value {@code fog.<region>} the dungeon sends (0–1, lamps) thins it:
 * {@code density × (1 − value)}. The far plane lies at {@link #FAR_PER_SIGHT} times the sight, as in the Veil
 * arena's mist: at the sight distance a thing is still about half there.
 */
final class FogMath {
    static final float SIGHT_RANGE = 20.0F;
    static final float MIN_SIGHT = 2.0F;
    static final float FAR_PER_SIGHT = 2.3F;
    /** About a second: fog strength and far plane move this many ticks from one region to the next. */
    static final int EASE_TICKS = 20;
    /** Share of the remaining distance the far plane moves per tick: 95 % in {@link #EASE_TICKS}. */
    static final float FAR_EASE = 1.0F - (float) Math.pow(0.05, 1.0 / EASE_TICKS);
    /** Mist brightness in the dark and at full light (fog colour factor). */
    static final float DARK = 0.30F;
    static final float BRIGHT = 0.85F;

    private FogMath() {
    }

    /** The density left after the dungeon's thinning value. */
    static float thinned(float density, float thin) {
        return clamp01(density) * (1.0F - clamp01(thin));
    }

    /** Sight in blocks for a density. */
    static float sight(float density) {
        return Math.max(MIN_SIGHT, SIGHT_RANGE * (1.0F - clamp01(density)));
    }

    /** Far plane for a region's density and thinning value. */
    static float far(float density, float thin) {
        return sight(thinned(density, thin)) * FAR_PER_SIGHT;
    }

    /**
     * The plane another fog source left ({@code current}) with ours mixed in by {@code amount}: never further than
     * {@code current}, and at full amount the nearer of the two (the thickest wins).
     */
    static float combine(float current, float ours, float amount) {
        float a = clamp01(amount);
        return current + (Math.min(current, ours) - current) * a;
    }

    /** One tick of the far plane towards its target: a share of the way, so no jump and no overshoot. */
    static float approach(float shown, float target) {
        return shown + (target - shown) * FAR_EASE;
    }

    /** One tick of a 0–1 strength towards its target: linear, full in {@link #EASE_TICKS}. */
    static float step(float shown, float target) {
        float max = 1.0F / EASE_TICKS;
        return shown + Math.max(-max, Math.min(max, target - shown));
    }

    /** Mist brightness for the light at the camera (0–1). */
    static float brightness(float light) {
        return DARK + (BRIGHT - DARK) * clamp01(light);
    }

    /** Also turns NaN (a bad value from the wire) into 0. */
    static float clamp01(float value) {
        return value > 0.0F ? Math.min(value, 1.0F) : 0.0F;
    }
}
