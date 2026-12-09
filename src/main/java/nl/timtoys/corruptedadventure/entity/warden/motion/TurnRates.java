package nl.timtoys.corruptedadventure.entity.warden.motion;

/**
 * How fast a warden turns, in degrees a tick (MOTION MB-2, §5.0 Q1: 8–10 a tick, following the tell at most 8).
 *
 * @param approach turning while it walks up
 * @param track    following the target during an attack's tell, until the lock
 * @param recovery turning in the punish window and while standing
 * @param accel    the most the turning speed changes in a tick
 */
public record TurnRates(float approach, float track, float recovery, float accel) {
    /** The standard of all four until a warden sets its own (Q1 = b). */
    public static final TurnRates STANDARD = new TurnRates(9.0F, 8.0F, 6.0F, 2.5F);

    public TurnRates {
        if (approach < 0.0F || track < 0.0F || recovery < 0.0F || accel <= 0.0F) {
            throw new IllegalArgumentException("turn rates must be positive");
        }
    }
}
