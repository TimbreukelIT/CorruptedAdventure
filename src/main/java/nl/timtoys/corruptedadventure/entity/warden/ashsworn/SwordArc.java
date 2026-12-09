package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

/**
 * Where the Ashsworn's sword passes in one tick of a swing (MOTION §5.0 Q2: the damage window follows the blade): the
 * wedge it sweeps from {@code fromDeg} to {@code toDeg} round his feet, the short way round (so a swing across his back
 * may pass ±180), and in that wedge a blade that runs from the hand ({@code handDist} out, {@code handUp} high) to the
 * tip ({@code tipDist}, {@code tipUp}). A fighter is hit where the blade crosses their body: close in it passes over
 * their head, near the tip it can be jumped. Angles in degrees from the aim, positive toward his left; distances and
 * heights in blocks from his feet.
 */
public record SwordArc(float fromDeg, float toDeg, float handDist, float handUp, float tipDist, float tipUp) {
    /** Half the blade's thickness plus a bit of grace, up and down. */
    static final double BLADE = 0.4;
    /** The blade's width sideways, so a fighter on the border of two ticks is not missed by both. */
    static final float EDGE_DEG = 6.0F;

    public SwordArc {
        if (Math.abs(wrap(toDeg - fromDeg)) >= 179.0F) {
            throw new IllegalArgumentException("one tick of a swing must sweep less than half a turn");
        }
    }

    /**
     * Whether a fighter at {@code left}/{@code forward} of his feet (local to the aim), with feet {@code feetUp} above his
     * floor and {@code height} tall, is hit in this tick.
     */
    public boolean hits(double left, double forward, double feetUp, double height) {
        double distance = Math.sqrt(left * left + forward * forward);
        if (distance > tipDist + BLADE * 2) {
            return false;
        }
        if (!covers((float) Math.toDegrees(Math.atan2(left, forward)), EDGE_DEG)) {
            return false;
        }
        double blade = bladeHeight(distance);
        return feetUp <= blade + BLADE && feetUp + height >= blade - BLADE;
    }

    /** Whether {@code angle} lies in the wedge, widened by {@code edge} degrees on both sides. */
    public boolean covers(float angle, float edge) {
        float span = wrap(toDeg - fromDeg);
        float along = span >= 0.0F ? wrap(angle - fromDeg) : -wrap(angle - fromDeg);
        return along >= -edge && along <= Math.abs(span) + edge;
    }

    /** The middle of the wedge, degrees. */
    public float middleDeg() {
        return wrap(fromDeg + wrap(toDeg - fromDeg) / 2.0F);
    }

    /** Height of the blade's lower edge at {@code distance} from his feet. */
    public double bladeHeight(double distance) {
        if (distance <= handDist) {
            return handUp;
        }
        double share = Math.min(1.0, (distance - handDist) / Math.max(0.1, tipDist - handDist));
        return handUp + (tipUp - handUp) * share;
    }

    /** Degrees into -180..180. */
    static float wrap(float degrees) {
        float d = degrees % 360.0F;
        if (d >= 180.0F) {
            d -= 360.0F;
        } else if (d < -180.0F) {
            d += 360.0F;
        }
        return d;
    }
}
