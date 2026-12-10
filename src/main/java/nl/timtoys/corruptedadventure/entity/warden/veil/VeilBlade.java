package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.util.Mth;

/**
 * Where the Veil Warden's sword (or staff) passes in one tick of a blow (MOTION §5.0 Q2: the damage window follows the
 * blade): the wedge from {@code fromDeg} to {@code toDeg} round its feet, and in it a blade that runs from the hand
 * ({@code handDist} out, {@code handUp} high) to the tip ({@code tipDist}, {@code tipUp}). A fighter is hit where the
 * blade crosses their body; close in, where the blade passes over them, the arm and the hilt still catch them
 * ({@link #hitsUnder}, a lighter blow). Angles in degrees from the aim, positive toward its left, and may run past 180
 * (behind it); distances and heights in blocks from its feet.
 */
public record VeilBlade(float fromDeg, float toDeg, float handDist, float handUp, float tipDist, float tipUp) {
    /** Half the blade's thickness plus a bit of grace, up and down. */
    static final double EDGE = 0.4;
    /** The blade's width sideways, so a fighter on the border of two ticks is not missed by both. */
    static final float EDGE_DEG = 6.0F;
    /** Under the blade, the arm and the hilt reach this far down over a fighter's head (not into the pit below). */
    static final double UNDER_REACH = 1.5;

    /**
     * Whether a fighter at {@code left}/{@code forward} of its feet (local to the aim), with feet {@code feetUp} above
     * its floor and {@code height} tall, is in the wedge this tick and the blade crosses them.
     */
    public boolean hits(double left, double forward, double feetUp, double height) {
        double distance = Math.sqrt(left * left + forward * forward);
        return distance <= tipDist + EDGE * 2 && inWedge(left, forward) && crosses(distance, feetUp, height);
    }

    /**
     * Whether a fighter in the wedge this tick stands under the blade, closer than where it comes down to them: the
     * blade passes over their head, the arm and the hilt catch them. Not who stands above the blade, nor deep below it.
     */
    public boolean hitsUnder(double left, double forward, double feetUp, double height) {
        double distance = Math.sqrt(left * left + forward * forward);
        if (distance > tipDist || !inWedge(left, forward)) {
            return false;
        }
        double over = bladeHeight(distance) - EDGE - (feetUp + height);
        return over > 0.0 && over <= UNDER_REACH;
    }

    private boolean inWedge(double left, double forward) {
        float angle = (float) Math.toDegrees(Math.atan2(left, forward));
        float middle = (fromDeg + toDeg) / 2.0F;
        float half = Math.abs(toDeg - fromDeg) / 2.0F + EDGE_DEG;
        return Math.abs(Mth.wrapDegrees(angle - middle)) <= half;
    }

    /** As {@link #hits}, for a thrust: a lane straight along the aim, {@code halfWidth} to either side. */
    public boolean hitsLane(double left, double forward, double feetUp, double height, double halfWidth) {
        if (forward < -EDGE || forward > tipDist + EDGE * 2 || Math.abs(left) > halfWidth) {
            return false;
        }
        return crosses(Math.max(0.0, forward), feetUp, height);
    }

    private boolean crosses(double distance, double feetUp, double height) {
        double blade = bladeHeight(distance);
        return feetUp <= blade + EDGE && feetUp + height >= blade - EDGE;
    }

    /** Height of the blade at {@code distance} from its feet. */
    public double bladeHeight(double distance) {
        if (distance <= handDist) {
            return handUp;
        }
        double share = Math.min(1.0, (distance - handDist) / Math.max(0.1, tipDist - handDist));
        return handUp + (tipUp - handUp) * share;
    }
}
