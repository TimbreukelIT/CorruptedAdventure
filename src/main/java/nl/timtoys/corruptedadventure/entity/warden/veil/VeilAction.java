package nl.timtoys.corruptedadventure.entity.warden.veil;

/**
 * What The Veil Warden is doing in the fight, with the timing its animation was made for
 * ({@code tools/textures/veil_warden_animations.py}): the tick the blow lands and the tick it is over.
 */
public enum VeilAction {
    /** Walking up to its prey. */
    NONE(0, 0, null),
    /** The wide sword sweep. */
    SWEEP(24, 44, "sweep"),
    /** The thrust of the staff. */
    THRUST(20, 36, "thrust"),
    /** The lantern flash: blinds and throws back. */
    FLASH(30, 48, "flash"),
    /** Phase 2: dissolving into the mist. */
    DISSOLVE(20, 20, "dissolve"),
    /** Phase 2: gone, somewhere in the mist. */
    HIDDEN(0, 0, null),
    /** Phase 2: the blow out of the mist, the lantern flaring first. */
    STRIKE(24, 40, "strike"),
    /** Phase 3: the two-handed blow that leaves the core low and open. */
    SLAM(24, 80, "slam");

    private final int impact;
    private final int length;
    private final String animation;

    VeilAction(int impact, int length, String animation) {
        this.impact = impact;
        this.length = length;
        this.animation = animation;
    }

    /** The tick of the blow. */
    public int impact() {
        return impact;
    }

    public int length() {
        return length;
    }

    /** The triggered animation, or null. */
    public String animation() {
        return animation;
    }
}
