package nl.timtoys.corruptedadventure.entity.warden.motion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WardenAttackSpecTest {
    @Test
    void sectionsFollowTheClipTicks() {
        WardenAttackSpec spec = WardenAttackSpec.of("sweep", 44, 24, 40).window(26);
        assertEquals(AttackSection.STARTUP, spec.section(0));
        assertEquals(AttackSection.STARTUP, spec.section(23));
        assertEquals(AttackSection.ACTIVE, spec.section(24));
        assertEquals(AttackSection.ACTIVE, spec.section(26));
        assertEquals(AttackSection.RECOVERY, spec.section(27));
        assertEquals(AttackSection.RECOVERY, spec.section(39));
        assertEquals(AttackSection.DONE, spec.section(40));
        assertEquals(3, spec.activeTicks());
    }

    @Test
    void theLockFallsSevenTicksBeforeTheBlow() {
        WardenAttackSpec spec = WardenAttackSpec.of("thrust", 36, 20, 27);
        assertEquals(13, spec.lockTick());
        assertTrue(spec.lockTick() <= spec.activeStart() - 6);
        assertTrue(spec.tracking(12));
        assertFalse(spec.tracking(13));
        assertEquals(WardenAttackSpec.TRACK_DEG_PER_TICK, spec.trackDegPerTick());
        assertEquals(0, spec.blendIn());
    }

    @Test
    void aBlendShiftsEverySection() {
        WardenAttackSpec spec = WardenAttackSpec.of("stagger_in", 14, 10, 14).blend(4);
        assertEquals(AttackSection.STARTUP, spec.section(13));
        assertEquals(AttackSection.ACTIVE, spec.section(14));
        assertEquals(AttackSection.RECOVERY, spec.section(15));
        assertEquals(AttackSection.DONE, spec.section(18));
        assertTrue(spec.tracking(spec.lockTick() + 3));
        assertFalse(spec.tracking(spec.lockTick() + 4));
    }

    @Test
    void anAttackOutOfOrderIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> WardenAttackSpec.of("x", 20, 24, 30));
        assertThrows(IllegalArgumentException.class, () -> WardenAttackSpec.of("x", 40, 24, 20));
        assertThrows(IllegalArgumentException.class, () -> WardenAttackSpec.of("x", 40, 24, 30).lock(25));
        assertThrows(IllegalArgumentException.class, () -> WardenAttackSpec.of("", 40, 24, 30));
        assertEquals(0, WardenAttackSpec.of("burst", 48, 5, 30).lockTick(), "an early blow locks at the start");
    }
}
