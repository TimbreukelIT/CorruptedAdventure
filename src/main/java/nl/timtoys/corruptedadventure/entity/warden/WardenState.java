package nl.timtoys.corruptedadventure.entity.warden;

/** What a seal warden is doing; synced to the client. */
public enum WardenState {
    /** A statue: no AI, nothing hurts it. */
    SLEEPING,
    /** The awakening plays: still invulnerable, no attacks. */
    WAKING,
    /** Fighting. */
    ACTIVE
}
