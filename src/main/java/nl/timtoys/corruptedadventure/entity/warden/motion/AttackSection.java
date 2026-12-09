package nl.timtoys.corruptedadventure.entity.warden.motion;

/** Where an attack is (MOTION MB-1): the tell, the damage window, the punish window, over. */
public enum AttackSection {
    STARTUP,
    ACTIVE,
    RECOVERY,
    DONE
}
