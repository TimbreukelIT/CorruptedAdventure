package nl.timtoys.corruptedadventure.temple.blend;

import net.minecraft.util.Mth;

/** The shape of the slope between a temple's edge and the land: pure arithmetic. */
public final class BlendProfile {
    /** Blocks of run per block of height at least, so a big difference gets a wider slope. */
    private static final double RUN_PER_RISE = 1.6;

    private BlendProfile() {
    }

    /** How wide the slope is for this difference in height; {@code vary} in [0, 1) makes its edge ragged. */
    public static double width(int width, int maxWidth, int difference, double vary) {
        double wanted = Math.min(maxWidth, Math.max(width, Math.abs(difference) * RUN_PER_RISE));
        return Math.min(maxWidth, wanted * (0.7 + 0.6 * vary));
    }

    /**
     * The ground (first free y) at {@code distance} outside the temple: {@code edge} against it, {@code natural} from
     * {@code width} on, never beyond either. With {@code terrace} above 1 it goes in ledges of about that height,
     * shifted by {@code vary}; 0 or 1 gives a smooth slope.
     */
    public static int height(double distance, double width, int edge, int natural, int terrace, double vary) {
        if (distance >= width) {
            return natural;
        }
        double t = Mth.smoothstep(Mth.clamp(distance / width, 0.0, 1.0));
        double height = Mth.lerp(t, edge, natural);
        if (terrace > 1 && Math.abs(natural - edge) > terrace) {
            double shift = vary * terrace;
            height = Math.floor((height + shift) / terrace) * terrace - shift + terrace * 0.5;
        }
        return Mth.clamp((int) Math.round(height), Math.min(edge, natural), Math.max(edge, natural));
    }
}
