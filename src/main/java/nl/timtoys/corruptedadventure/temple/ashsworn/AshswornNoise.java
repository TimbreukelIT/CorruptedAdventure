package nl.timtoys.corruptedadventure.temple.ashsworn;

/** The temple's own dice and the shape of its ruin: pure functions of the position and the world's salt. */
final class AshswornNoise {
    /** Where the outer ring has given way (degrees in the plan) and half the width of each fall; clear of both gates. */
    private static final double[][] BREACHES = {{18.0, 17.0}, {158.0, 13.0}, {222.0, 20.0}, {318.0, 11.0}};

    private final long salt;

    AshswornNoise(long salt) {
        this.salt = salt;
    }

    long salt() {
        return salt;
    }

    double roll(int u, int y, int w) {
        long h = salt ^ u * 0x9E3779B97F4A7C15L ^ y * 0xC2B2AE3D27D4EB4FL ^ w * 0x165667B19E3779F9L;
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        return ((h ^ (h >>> 31)) >>> 11) * 0x1.0p-53;
    }

    boolean chance(int u, int y, int w, double chance) {
        return roll(u, y + 1000, w) < chance;
    }

    /** Smooth value noise 0..1 over the plan, one feature per {@code scale} blocks. */
    double smooth(int u, int w, double scale, int channel) {
        double x = u / scale;
        double z = w / scale;
        int x0 = (int) Math.floor(x);
        int z0 = (int) Math.floor(z);
        double fx = fade(x - x0);
        double fz = fade(z - z0);
        double near = roll(x0, channel, z0) * (1 - fx) + roll(x0 + 1, channel, z0) * fx;
        double far = roll(x0, channel, z0 + 1) * (1 - fx) + roll(x0 + 1, channel, z0 + 1) * fx;
        return near * (1 - fz) + far * fz;
    }

    private static double fade(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    /** 0 where the outer ring still stands, up to 1 in the heart of a collapse; ragged at the edges. */
    double collapse(int u, int w) {
        double degrees = Math.toDegrees(Math.atan2(w, u));
        double worst = 0.0;
        for (double[] breach : BREACHES) {
            double off = Math.abs(Math.IEEEremainder(degrees - breach[0], 360.0)) + (smooth(u, w, 3.0, 71) - 0.5) * 9.0;
            worst = Math.max(worst, Math.min(1.0, (breach[1] - off) / (breach[1] * 0.55)));
        }
        return Math.max(0.0, worst);
    }
}
