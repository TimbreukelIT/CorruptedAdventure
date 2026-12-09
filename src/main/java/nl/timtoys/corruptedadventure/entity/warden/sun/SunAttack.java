package nl.timtoys.corruptedadventure.entity.warden.sun;

/** The Sun Warden's attacks: animation, length and the tick the blow lands. */
enum SunAttack {
    SWEEP(SunWardenAnimations.SWEEP, SunWardenTimings.SWEEP, SunWardenTimings.SWEEP_HIT),
    THROW(SunWardenAnimations.THROW, SunWardenTimings.THROW, SunWardenTimings.THROW_RELEASE),
    SPIKES(SunWardenAnimations.SPIKES, SunWardenTimings.SPIKES, SunWardenTimings.SPIKES_STRIKE),
    STORM_CALL(SunWardenAnimations.STORM_CALL, SunWardenTimings.STORM_CALL, SunWardenTimings.STORM_GUST);

    final String animation;
    final int length;
    final int hit;

    SunAttack(String animation, int length, int hit) {
        this.animation = animation;
        this.length = length;
        this.hit = hit;
    }
}
