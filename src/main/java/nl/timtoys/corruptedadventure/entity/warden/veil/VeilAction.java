package nl.timtoys.corruptedadventure.entity.warden.veil;

/**
 * What The Veil Warden shows the client it is doing, synced with the tick it began ({@link TheVeilWarden#actionTicks}):
 * how solid to draw it (dissolving, hidden, coming out of the mist), where its core is during a slam, and when the mist
 * flares. The timing is the attack runner's ({@link VeilWardenMotion}).
 */
public enum VeilAction {
    /** Walking, standing, lingering. */
    NONE,
    /** One of its other blows. */
    ATTACK,
    /** Phase 2: dissolving into the mist ({@link VeilWardenMotion#DISSOLVE_TICKS}). */
    DISSOLVE,
    /** Phase 2: gone; the last {@link VeilWardenMotion#APPEAR_LEAD} ticks it stands where it will come out. */
    HIDDEN,
    /** Phase 2: the blow out of the mist. */
    STRIKE,
    /** Phase 3: the two-handed blow that leaves the core low and open. */
    SLAM
}
