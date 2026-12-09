package nl.timtoys.corruptedadventure.temple.ashsworn;

import java.util.ArrayList;
import java.util.List;

/**
 * The measures of the Temple of the Broken Spring (concept plate of border 3→4, the arena grown to Ø 55 by the decision
 * of 2026-12-07), in the temple's own frame: {@code u} across, {@code w} towards the gorge (the water gate at +w, the
 * main gate at −w), {@code y} above the arena floor (the floor's blocks are y 0, a fighter stands at y 1). The temple
 * generator and the fight read the same plan, so the channels and the flood land exactly on the floor that was built.
 */
public final class AshswornArenaPlan {
    /** The fighting floor is Ø 55: floor blocks lie within this of the middle. Everything else follows from it. */
    public static final double RADIUS = 27.5;
    private static final int EDGE = (int) RADIUS;
    /** Round it the podium wall (too high to climb), three tiers of stands and the arcade wall. */
    public static final double PODIUM_OUTER = RADIUS + 2.0;
    public static final int PODIUM_HEIGHT = 5;
    public static final double STANDS_OUTER = PODIUM_OUTER + 6.0;
    public static final double WALL_OUTER = STANDS_OUTER + 2.0;
    public static final int WALL_HEIGHT = 20;
    /** The air above the floor that belongs to the arena (open roof). */
    public static final int CLEAR_HEIGHT = 28;
    /** The temple is built after vegetation: what grew in its footprint is cleared this high. */
    public static final int CANOPY_HEIGHT = 40;
    /** The dais in the middle: 7 × 7, flush with the floor. */
    public static final int DAIS_HALF = 3;
    /** The four seal pedestals stand at (±, ±) this, right on the lava ring. */
    public static final int PEDESTAL_OFFSET = (int) Math.round(RADIUS * 0.47);
    public static final double LAVA_RING = PEDESTAL_OFFSET * 1.4142;
    /** Eight great pillars of 3 × 3 for cover, on this radius. */
    public static final double PILLAR_RADIUS = RADIUS * 0.84;
    public static final int PILLAR_HEIGHT = 13;
    /** Half widths of the gate openings (7 and 11 wide) and their heights; both gates stand in the podium wall. */
    public static final int MAIN_GATE_HALF = 3;
    public static final int MAIN_GATE_HEIGHT = 9;
    public static final int WATER_GATE_HALF = 5;
    public static final int WATER_GATE_HEIGHT = 9;
    /** The gates fill the columns w = ±GATE_NEAR..±GATE_FAR. */
    public static final int GATE_NEAR = EDGE + 1;
    public static final int GATE_FAR = EDGE + 2;
    /** The weir basin behind the water gate: |u| ≤ half, w up to BASIN_END; water y 1..LEVEL. */
    public static final int BASIN_HALF = 7;
    public static final int BASIN_END = EDGE + 14;
    public static final int BASIN_LEVEL = 5;
    /** The forecourt before the main gate, with the two gate towers. */
    public static final int COURT_HALF = 11;
    public static final int COURT_END = -(EDGE + 21);
    /** The hot spring beside the forecourt, and the dry spring on its other side. */
    public static final int SPRING_U = -(COURT_HALF + 7);
    public static final int SPRING_W = COURT_END + 6;
    /** How far under the floor the basin's falls are drawn into the gorge. */
    public static final int FALL_DEPTH = 28;

    /** A column of the floor: u and w. */
    public record Cell(int u, int w) {
    }

    private AshswornArenaPlan() {
    }

    public static boolean inArena(int u, int w) {
        return u * u + w * w <= RADIUS * RADIUS;
    }

    public static boolean isDais(int u, int w) {
        return Math.abs(u) <= DAIS_HALF && Math.abs(w) <= DAIS_HALF;
    }

    public static List<Cell> pedestals() {
        int o = PEDESTAL_OFFSET;
        return List.of(new Cell(o, o), new Cell(-o, o), new Cell(-o, -o), new Cell(o, -o));
    }

    /** Whether a floor column is part of the lava channels: the cross from the dais and the ring. */
    public static boolean isChannel(int u, int w, int ringWidth, int crossWidth) {
        if (!inArena(u, w) || isDais(u, w)) {
            return false;
        }
        double d = Math.sqrt((double) u * u + (double) w * w);
        if (d >= LAVA_RING - ringWidth / 2.0 && d < LAVA_RING + ringWidth / 2.0) {
            return true;
        }
        int low = -(crossWidth - 1) / 2;
        int high = crossWidth / 2;
        return u >= low && u <= high || w >= low && w <= high;
    }

    /** Whether a channel column cools into a bridge: within {@code reach} of a pedestal. */
    public static boolean isBridge(int u, int w, double reach) {
        for (Cell p : pedestals()) {
            double du = u - p.u();
            double dw = w - p.w();
            if (du * du + dw * dw <= reach * reach) {
                return true;
            }
        }
        return false;
    }

    /** The middle columns of the eight 3 × 3 pillars. */
    public static List<Cell> pillars() {
        List<Cell> out = new ArrayList<>(8);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI / 8.0 + i * Math.PI / 4.0;
            out.add(new Cell((int) Math.round(PILLAR_RADIUS * Math.cos(a)), (int) Math.round(PILLAR_RADIUS * Math.sin(a))));
        }
        return out;
    }

    public static boolean isPillar(int u, int w) {
        for (Cell p : pillars()) {
            if (Math.abs(u - p.u()) <= 1 && Math.abs(w - p.w()) <= 1) {
                return true;
            }
        }
        return false;
    }
}
