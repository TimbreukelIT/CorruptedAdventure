package nl.timtoys.corruptedadventure.entity.warden.sun;

/** Where the sand of phase 2 lies: crests that slide across the arena. Pure, in the temple shape's coordinates. */
final class SunDunes {
    /** Layers of the highest crest; at 5 a player still steps up onto it. */
    static final int MAX_LAYERS = 5;
    private static final double PERIOD = 15.0;
    private static final double HALF_WIDTH = 4.0;

    private SunDunes() {
    }

    /** Sand layers at floor column (x, z) after the dunes have slid {@code shift} blocks. */
    static int layers(int x, int z, double shift) {
        double along = x + 2.5 * Math.sin(z * 0.24) - shift;
        double fromCrest = Math.abs(along - Math.round(along / PERIOD) * PERIOD);
        if (fromCrest >= HALF_WIDTH) {
            return 0;
        }
        return (int) Math.ceil(MAX_LAYERS * (1.0 - fromCrest / HALF_WIDTH));
    }
}
