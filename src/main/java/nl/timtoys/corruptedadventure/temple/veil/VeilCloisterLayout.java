package nl.timtoys.corruptedadventure.temple.veil;

/**
 * The measures of the Veil Cloister (the temple of The Veil Warden, border 1-2), in its own coordinates (those of
 * {@code TempleDesign}): x runs across the dry gully, z along it (and along the border), y = 0 is the level you walk on
 * in the courtyard (the floor blocks lie at y = -1). The front is +z: the bell tower stands over that gate. The generator
 * ({@link VeilCloisterBlocks}) and the fight (what breaks, where the warden may go) read the same numbers.
 */
public final class VeilCloisterLayout {
    /**
     * The radius of the fighting floor: the courtyard reaches |x|, |z| up to this (39 x 39). The one size of the temple:
     * the walls, pedestals, falling strip, floor seal and gully all follow it.
     */
    public static final int COURT = 19;
    /** The line of pillars of the covered gallery, 3 wide up to {@link #WALL} - 1. */
    public static final int PILLARS = COURT + 1;
    /** The outer wall (47 x 47). */
    public static final int WALL = PILLARS + 3;
    /** The floor of the upper tribune, on top of the lower gallery, and its roof. */
    public static final int TRIBUNE = 6;
    public static final int ROOF = 12;
    /** Half the width and the height of the two gate openings (5 wide) in the front and back walls. */
    public static final int GATE_HALF = 2;
    public static final int GATE_HEIGHT = 6;
    /** The four seal pedestals stand at (+-PEDESTAL, 0, +-PEDESTAL). */
    public static final int PEDESTAL = (COURT * 11 + 9) / 19;
    /** The strip of floor that falls in phase 3 (9 x 31), along the old river bed; the 3 x 3 plinth stays. */
    public static final int COLLAPSE_HALF_X = COURT / 5 + 1;
    public static final int COLLAPSE_HALF_Z = COURT - 4;
    /** The y of the bed blocks under the courtyard: the fall is {@code -BED - 1} blocks. */
    public static final int BED = -7;
    /** The pillars that break off in phase 3, as (x, z). */
    public static final int[][] BREAKING_PILLARS = {{-PILLARS, 12 - PILLARS}, {-PILLARS, PILLARS - 8},
            {8 - PILLARS, PILLARS}, {PILLARS - 12, PILLARS}, {PILLARS, 8 - PILLARS}};
    public static final int PILLAR_TOP = 4;
    /** The bell tower over the front gate: |x| up to this, z from {@link #WALL} to -{@link #TOWER_FRONT}. */
    public static final int TOWER_HALF = 5;
    public static final int TOWER_FRONT = -(WALL + 5);
    public static final int TOWER_TOP = 33;
    /** How far the temple reaches from its centre with its gully (see {@link VeilGully}). */
    public static final int REACH_X = WALL + 55;
    public static final int REACH_Z = WALL + 88;
    /** How far the courtyard lies under the land around it. */
    public static final int SUNK = 14;
    /** The lowest and highest y the building itself touches. */
    public static final int MIN_Y = BED - 14;
    public static final int MAX_Y = TOWER_TOP + 9;

    private VeilCloisterLayout() {
    }

    /** Whether a pillar stands at this place along a side: every fourth block out from the gates, one in each corner. */
    public static boolean isPillarSpot(int along) {
        int out = Math.abs(along);
        return out != 0 && out <= PILLARS && (PILLARS - out) % 4 == 0;
    }

    /** Whether (x, z) lies in the strip that collapses in phase 3. */
    public static boolean inCollapseStrip(int x, int z) {
        return Math.abs(x) <= COLLAPSE_HALF_X && Math.abs(z) <= COLLAPSE_HALF_Z && !onPlinth(x, z);
    }

    /** The 3 x 3 under the statue. */
    public static boolean onPlinth(int x, int z) {
        return Math.abs(x) <= 1 && Math.abs(z) <= 1;
    }

    /** The height of the steps at the two ends of the pit, so whoever fell can climb out: the top block's y. */
    public static int pitStepTop(int z) {
        int fromEnd = COLLAPSE_HALF_Z - Math.abs(z);
        return Math.max(BED, -2 - fromEnd);
    }
}
