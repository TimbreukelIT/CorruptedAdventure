package nl.timtoys.corruptedadventure.entity.warden.motion;

/**
 * Hysteresis around the distance a warden keeps (MOTION MB-4): it stops below {@code stop} and walks again only beyond
 * {@code go}, so a player standing on the edge does not make it twitch between walking and standing.
 */
public final class StandOff {
    private final double stop;
    private final double go;
    private boolean moving = true;

    public StandOff(double stop, double go) {
        if (go < stop) {
            throw new IllegalArgumentException("go " + go + " must not be below stop " + stop);
        }
        this.stop = stop;
        this.go = go;
    }

    /** Whether it walks at {@code distance} from its target, after what it did before. */
    public boolean wantsToMove(double distance) {
        moving = moving ? distance > stop : distance > go;
        return moving;
    }

    /** Forgets the last answer: the next one starts as walking. */
    public void reset() {
        moving = true;
    }
}
