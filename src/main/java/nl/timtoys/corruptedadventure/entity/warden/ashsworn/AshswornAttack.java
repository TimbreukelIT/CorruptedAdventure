package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

/** His three blows: the animation, the tick the blow lands (as in the animation) and the tick he is free again. */
public enum AshswornAttack {
    /** The flat cut across his front, with an arc of sparks. */
    SWEEP("sweep", 26, 48),
    /** The sword driven into the floor; the seal heart opens. */
    SLAM("slam", 30, 60),
    /** The ash grip: hauls those far off towards him. */
    GRAB("grab", 24, 40);

    private final String animation;
    private final int hitTick;
    private final int endTick;

    AshswornAttack(String animation, int hitTick, int endTick) {
        this.animation = animation;
        this.hitTick = hitTick;
        this.endTick = endTick;
    }

    public String animation() {
        return animation;
    }

    public int hitTick() {
        return hitTick;
    }

    public int endTick() {
        return endTick;
    }
}
