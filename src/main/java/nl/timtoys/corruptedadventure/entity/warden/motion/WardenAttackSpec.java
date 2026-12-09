package nl.timtoys.corruptedadventure.entity.warden.motion;

/**
 * One attack: the one source of its clip and its server damage (MOTION MB-1). Ticks are clip time; the runner counts from
 * the trigger and shifts by {@link #blendIn} (0 for attacks from stance, so clip time is server time).
 *
 * @param clip            trigger name of the clip on the warden's attack controller
 * @param length          clip length in ticks ({@code animation_length × 20}; the {@code AnimationContactTest} checks it)
 * @param lockTick        the aim freezes: no more turning, the telegraph holds; usually {@code activeStart − 7}. 0 for
 *                        an attack that never turns (a burst around it)
 * @param activeStart     first damage tick = the {@code contact} marker of the clip
 * @param activeEnd       last damage tick; the window between follows the blade (one tick when equal)
 * @param recoveryEnd     from here it may walk and choose again (at most {@code length})
 * @param trackDegPerTick turning speed while it follows the target before the lock
 * @param blendIn         0 for attacks; {@link WardenControllers#INTERRUPT_BLEND} for stagger, phase clips and death
 * @param interruptDamage a single hit of at least this much breaks the attack off; 0 or less: never (the standard)
 */
public record WardenAttackSpec(String clip, int length, int lockTick, int activeStart, int activeEnd, int recoveryEnd,
                               float trackDegPerTick, int blendIn, float interruptDamage) {
    /** Ticks between the lock and the blow (Mowzie's Wroughtnaut and Cataclysm's Monstrosity: 7; DS3 ≥ 340 ms). */
    public static final int LOCK_LEAD = 7;
    /** Turning while it follows during the tell (MOTION §5.0 Q1: at most 8 degrees a tick). */
    public static final float TRACK_DEG_PER_TICK = 8.0F;

    public WardenAttackSpec {
        if (clip == null || clip.isBlank()) {
            throw new IllegalArgumentException("an attack needs a clip");
        }
        if (lockTick < 0 || lockTick > activeStart || activeStart > activeEnd || activeEnd > recoveryEnd
                || recoveryEnd > length || blendIn < 0 || trackDegPerTick < 0.0F) {
            throw new IllegalArgumentException("attack " + clip + ": needs 0 <= lock " + lockTick + " <= active "
                    + activeStart + ".." + activeEnd + " <= recovery " + recoveryEnd + " <= length " + length);
        }
    }

    /** An attack with one damage tick, the lock {@link #LOCK_LEAD} before it and the standard tracking. */
    public static WardenAttackSpec of(String clip, int length, int activeStart, int recoveryEnd) {
        return new WardenAttackSpec(clip, length, Math.max(0, activeStart - LOCK_LEAD), activeStart, activeStart,
                recoveryEnd, TRACK_DEG_PER_TICK, 0, 0.0F);
    }

    /** The same with a damage window up to and including {@code activeEnd}. */
    public WardenAttackSpec window(int activeEnd) {
        return new WardenAttackSpec(clip, length, lockTick, activeStart, activeEnd, recoveryEnd, trackDegPerTick, blendIn,
                interruptDamage);
    }

    public WardenAttackSpec lock(int lockTick) {
        return new WardenAttackSpec(clip, length, lockTick, activeStart, activeEnd, recoveryEnd, trackDegPerTick, blendIn,
                interruptDamage);
    }

    public WardenAttackSpec track(float degPerTick) {
        return new WardenAttackSpec(clip, length, lockTick, activeStart, activeEnd, recoveryEnd, degPerTick, blendIn,
                interruptDamage);
    }

    public WardenAttackSpec blend(int blendIn) {
        return new WardenAttackSpec(clip, length, lockTick, activeStart, activeEnd, recoveryEnd, trackDegPerTick, blendIn,
                interruptDamage);
    }

    public WardenAttackSpec interruptedBy(float damage) {
        return new WardenAttackSpec(clip, length, lockTick, activeStart, activeEnd, recoveryEnd, trackDegPerTick, blendIn,
                damage);
    }

    /** The section at runner tick {@code t} (ticks since the trigger, blend included). */
    public AttackSection section(int t) {
        int clipTick = t - blendIn;
        if (clipTick < activeStart) {
            return AttackSection.STARTUP;
        }
        if (clipTick <= activeEnd) {
            return AttackSection.ACTIVE;
        }
        return clipTick < recoveryEnd ? AttackSection.RECOVERY : AttackSection.DONE;
    }

    /** Whether it still follows its target at runner tick {@code t}. */
    public boolean tracking(int t) {
        return t < lockTick + blendIn;
    }

    /** Damage ticks in the window. */
    public int activeTicks() {
        return activeEnd - activeStart + 1;
    }
}
