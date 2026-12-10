package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

/**
 * The frames of the Unbound Warden's phase clips that the server and the renderer follow ({@code unbind}, {@code sink}),
 * and the numbers of the plates' circle and his lean. The frames are the clip's own ticks: a phase clip starts with the
 * interrupt blend, so its tick 0 falls {@link #PHASE_BLEND} ticks after the phase started ({@link #clipTick}).
 */
final class UnboundTimings {
    /** The blend in front of {@code unbind}, {@code sink} and {@code death}. */
    static final int PHASE_BLEND = WardenControllers.INTERRUPT_BLEND;
    /** {@code unbind}: the chains snap ... */
    static final int CHAINS_SNAP = 30;
    /** ... and have whipped away to nothing; the renderer stops drawing them. */
    static final int CHAINS_GONE = 35;
    static final int UNBIND_ROAR = 32;
    /** {@code sink}: pulled back to the edge until here, then he falls ... */
    static final int SINK_PULL = 20;
    /** ... and grabs the edge here; from here he may attack again once the phase change is over. */
    static final int SINK_GRAB = 32;
    /**
     * The server sets his fall this many ticks ahead of the clip: the client draws his position about that far behind
     * (it comes every other tick and is smoothed over three), the clip itself not.
     */
    static final int SINK_LEAD = 2;
    /** Ticks of the blend back to the stance after a triggered clip. */
    static final int RETURN_BLEND = 6;

    /** Radians a tick the plates circle, bound and unbound, and the ticks the change between the two takes. */
    static final float ORBIT_BOUND = 0.008F;
    static final float ORBIT_UNBOUND = 0.075F;
    static final float ORBIT_EASE = 20.0F;
    /** How far the plates circle out once he is unbound (1 while bound). */
    static final float SPREAD_UNBOUND = 1.35F;
    private static final float SPREAD_STRAINED = 0.7F;
    private static final int STRAIN_FROM = 8;
    private static final int BURST_TICKS = 20;
    /** The burst's overshoot (an ease-out-back): the plates fly out to about 1.5 before they settle. */
    private static final double BURST_BACK = 3.5;

    /** Degrees he leans into a full drift, forward and sideways, and the share of the way he eases there each tick. */
    static final float LEAN_FORWARD = 7.0F;
    static final float LEAN_SIDE = 4.0F;
    static final float LEAN_EASE = 0.15F;

    private UnboundTimings() {
    }

    /** The phase clip's tick {@code phaseAge} ticks after the phase started; negative during the blend. */
    static int clipTick(int phaseAge) {
        return phaseAge - PHASE_BLEND;
    }

    /**
     * Where he is {@code t} ticks into the fall to the pit's edge (1 to {@link #SINK_GRAB}): pulled back from
     * {@code from} to the edge above {@code spot} (easing in and out) until {@link #SINK_PULL}, then straight down
     * {@code depth} blocks, faster and faster like a fall, onto {@code spot} at {@link #SINK_GRAB}.
     */
    static Vec3 sinkPath(Vec3 from, Vec3 spot, double depth, int t) {
        Vec3 edge = spot.add(0.0, depth, 0.0);
        if (t <= SINK_PULL) {
            double share = (1.0 - Math.cos(Math.PI * Math.max(0, t) / SINK_PULL)) / 2.0;
            return from.add(edge.subtract(from).scale(share));
        }
        double fall = Math.min(1.0, (double) (t - SINK_PULL) / (SINK_GRAB - SINK_PULL));
        return edge.add(0.0, -depth * fall * fall, 0.0);
    }

    /**
     * The plates' spread {@code age} ticks into phase 2: they draw in while the chains strain, burst out when they snap
     * and settle at {@link #SPREAD_UNBOUND}.
     */
    static float spread(int age) {
        if (age < STRAIN_FROM) {
            return 1.0F;
        }
        if (age < CHAINS_SNAP) {
            float share = (float) (age - STRAIN_FROM) / (CHAINS_SNAP - STRAIN_FROM);
            return Mth.lerp(share * share, 1.0F, SPREAD_STRAINED);
        }
        if (age < CHAINS_SNAP + BURST_TICKS) {
            double x = (double) (age - CHAINS_SNAP) / BURST_TICKS - 1.0;
            double eased = 1.0 + (BURST_BACK + 1.0) * x * x * x + BURST_BACK * x * x;
            return (float) (SPREAD_STRAINED + (SPREAD_UNBOUND - SPREAD_STRAINED) * eased);
        }
        return SPREAD_UNBOUND;
    }
}
