package nl.timtoys.corruptedadventure.entity.warden.motion;

/**
 * How a warden walks (MOTION MB-4); a warden may change it per phase.
 *
 * @param walkTurnDeg  turning while it walks, degrees a tick
 * @param accelTicks   ticks from standing to full speed (10–15)
 * @param decelTicks   ticks from full speed to standing when it stops walking (6–8); a plant before an attack is at once
 * @param turnFirstDeg further off its way than this, it stands and turns first
 * @param stopRange    it stops walking this near its target ({@link StandOff})
 * @param goRange      and walks again only beyond this
 * @param glide        it floats: moved by its velocity instead of walking input (Veil and Unbound in phase 2)
 */
public record WardenGait(float walkTurnDeg, int accelTicks, int decelTicks, float turnFirstDeg,
                         double stopRange, double goRange, boolean glide) {
    /** The standard until a warden sets its own. */
    public static final WardenGait STANDARD = new WardenGait(9.0F, 12, 7, 60.0F, 5.0, 7.0, false);

    public WardenGait {
        if (accelTicks < 1 || decelTicks < 1 || walkTurnDeg <= 0.0F || turnFirstDeg <= 0.0F || goRange < stopRange) {
            throw new IllegalArgumentException("invalid gait");
        }
    }

    public StandOff standOff() {
        return new StandOff(stopRange, goRange);
    }

    public WardenGait gliding(boolean glide) {
        return new WardenGait(walkTurnDeg, accelTicks, decelTicks, turnFirstDeg, stopRange, goRange, glide);
    }
}
