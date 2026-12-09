package nl.timtoys.corruptedadventure.entity.warden.motion;

/** Why a running attack was broken off (MOTION MB-1, MB-7). */
public enum CancelReason {
    /** A scripted stagger (dew wave, a seal, a heavy hit above {@link WardenAttackSpec#interruptDamage}). */
    STUN,
    /** The next phase starts. */
    PHASE,
    DEATH,
    /** Back to a statue (the fight was given up or reset). */
    SLEEP
}
