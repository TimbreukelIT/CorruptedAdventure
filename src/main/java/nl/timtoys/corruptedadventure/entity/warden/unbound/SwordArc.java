package nl.timtoys.corruptedadventure.entity.warden.unbound;

/**
 * Where the Unbound Warden's sword passes in one tick of its sweep (MOTION §5.0 Q2: the damage window follows the
 * blade): the wedge from {@code fromDeg} to {@code toDeg} around his feet, and in that wedge a blade that runs from the
 * hilt ({@code hiltDist} out, {@code hiltUp} high) to the point ({@code tipDist}, {@code tipUp}). A fighter is hit where
 * the blade crosses their body. Angles in degrees from the aim, positive toward his left; distances and heights in
 * blocks from his feet.
 */
public record SwordArc(float fromDeg, float toDeg, float hiltDist, float hiltUp, float tipDist, float tipUp) {
    /** Half the blade's thickness plus a little grace, up and down. */
    static final double BLADE = 0.45;
    /** The blade's width sideways, so a fighter on the border of two ticks is not missed by both. */
    static final float EDGE_DEG = 6.0F;

    /**
     * Whether a fighter at {@code left}/{@code forward} of his feet (local to the aim), with feet {@code feetUp} above
     * his and {@code height} tall, is hit in this tick.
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

    /** Height of the blade at {@code distance} from his feet. */
    public double bladeHeight(double distance) {
        if (distance <= hiltDist) {
            return hiltUp;
        }
        double share = Math.min(1.0, (distance - hiltDist) / Math.max(0.1, tipDist - hiltDist));
        return hiltUp + (tipUp - hiltUp) * share;
    }
}
