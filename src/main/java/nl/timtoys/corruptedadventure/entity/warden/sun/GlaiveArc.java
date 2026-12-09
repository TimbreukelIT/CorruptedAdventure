package nl.timtoys.corruptedadventure.entity.warden.sun;

/**
 * Where the glaive passes in one tick of a sweep (MOTION §5.0 Q2: the damage window follows the blade): the wedge from
 * {@code fromDeg} to {@code toDeg} around its feet, and in that wedge a blade that runs from the hand
 * ({@code handDist} out, {@code handUp} high) down to the tip ({@code tipDist}, {@code tipUp}). A fighter is hit where
 * the blade crosses their body: a low mow far out (Q6, jump over it near the tip), over their head close in.
 * Angles in degrees from the aim, positive toward its left; distances and heights in blocks from its feet.
 */
public record GlaiveArc(float fromDeg, float toDeg, float handDist, float handUp, float tipDist, float tipUp) {
    /** Half the blade's thickness plus a bit of grace, up and down. */
    static final double BLADE = 0.35;
    /** The blade's width sideways, so a fighter on the border of two ticks is not missed by both. */
    static final float EDGE_DEG = 6.0F;

    /**
     * Whether a fighter at {@code left}/{@code forward} of its feet (local to the aim), with feet {@code feetUp} above
     * its floor and {@code height} tall, is hit in this tick.
     */
    public boolean hits(double left, double forward, double feetUp, double height) {
        double distance = Math.sqrt(left * left + forward * forward);
        if (distance > tipDist + BLADE * 2) {
            return false;
        }
        double angle = Math.toDegrees(Math.atan2(left, forward));
        float low = Math.min(fromDeg, toDeg) - EDGE_DEG;
        float high = Math.max(fromDeg, toDeg) + EDGE_DEG;
        if (angle < low || angle > high) {
            return false;
        }
        double blade = bladeHeight(distance);
        return feetUp <= blade + BLADE && feetUp + height >= blade - BLADE;
    }

    /** Height of the blade's lower edge at {@code distance} from its feet. */
    public double bladeHeight(double distance) {
        if (distance <= handDist) {
            return handUp;
        }
        double share = Math.min(1.0, (distance - handDist) / Math.max(0.1, tipDist - handDist));
        return handUp + (tipUp - handUp) * share;
    }
}
