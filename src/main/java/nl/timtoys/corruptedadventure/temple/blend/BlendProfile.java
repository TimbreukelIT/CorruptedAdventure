package nl.timtoys.corruptedadventure.temple.blend;

import net.minecraft.util.Mth;

/** The shape of the slope between a temple's edge and the land: pure arithmetic. */
public final class BlendProfile {
    /** Blocks of run per block of height at least, so a big difference gets a wider slope. */
    private static final double RUN_PER_RISE = 2.2;
    /** From this difference in height on, the block-to-block raggedness is gone: on a slope it reads as a checkerboard. */
    private static final double CALM_RISE = 8.0;

    private BlendProfile() {
    }

    /** How wide the slope is for this difference in height; {@code vary} in [0, 1) makes its edge ragged. */
    public static double width(int width, int maxWidth, int difference, double vary) {
        double wanted = Math.min(maxWidth, Math.max(width, Math.abs(difference) * RUN_PER_RISE));
        return Math.min(maxWidth, wanted * (0.7 + 0.6 * vary));
    }

    /**
     * The distance the slope is drawn at: bent by broad noise ({@code coarse}) and, only on low slopes, frayed by fine
     * noise ({@code fine}); both in [0, 1).
     */
    public static double ragged(double outside, double coarse, double fine, int difference) {
        double fray = Math.max(0.0, 1.0 - Math.abs(difference) / CALM_RISE);
        return Math.max(Math.min(outside, 1.0), outside + (coarse - 0.5) * 8.0 + (fine - 0.5) * 3.0 * fray);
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
