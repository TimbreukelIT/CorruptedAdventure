package nl.timtoys.corruptedadventure.temple.ashsworn;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import nl.timtoys.corruptedadventure.worldgen.densityfunction.IslandField;

import javax.annotation.Nullable;
import java.util.Comparator;

/**
 * Where the Temple of the Broken Spring stands: on the rim of the horseshoe gorge of {@code verdant_falls} nearest to a
 * point of boundary 3→4, behind the back of its amphitheatre. The temple is turned to the compass direction nearest to
 * the gorge's own axis. Pure: gorges and their ground are functions of the seed.
 */
public final class AshswornGorge {
    /** The temple's middle lies this far behind the gorge's edge: the weir basin hangs out over it. */
    static final int BEHIND_EDGE = AshswornArenaPlan.BASIN_END - 5;
    /** The ground has fallen this far below the rim where the edge is. */
    private static final double DROP = 8.0;
    private static final int SEARCH_BACK = 24;
    private static final int SEARCH_OUT = 24;
    /** Arc cells (~700 blocks each) tried either way where a cell has no gorge. */
    private static final int CELLS = 8;
    private static final double CELL = 700.0;

    /** The temple's middle column and the way from it towards the gorge. */
    public record Site(int x, int z, Direction toGorge, int gorge) {
    }

    private AshswornGorge() {
    }

    /** The site at the gorge nearest to (x, z), or null where no gorge is near. */
    @Nullable
    public static Site near(IslandField field, int x, int z) {
        double radius = Math.max(1.0, Math.hypot(x, z));
        double angle = Math.atan2(z, x);
        for (int step = 0; step <= CELLS; step++) {
            for (int sign = 1; sign >= (step == 0 ? 1 : -1); sign -= 2) {
                double a = angle + sign * step * CELL / radius;
                int px = Mth.floor(radius * Math.cos(a));
                int pz = Mth.floor(radius * Math.sin(a));
                IslandField.GorgeSite gorge = field.gorgesNear(px, pz).stream()
                        .min(Comparator.comparingDouble(g -> Math.hypot(g.centreX() - px, g.centreZ() - pz)))
                        .orElse(null);
                if (gorge != null) {
                    return at(field, gorge);
                }
            }
        }
        return null;
    }

    static Site at(IslandField field, IslandField.GorgeSite gorge) {
        Direction out = Direction.getNearest((float) gorge.outX(), 0.0F, (float) gorge.outZ());
        // The back of the amphitheatre's wall line.
        int bx = Mth.floor(gorge.centreX() - gorge.outX() * gorge.depth());
        int bz = Mth.floor(gorge.centreZ() - gorge.outZ() * gorge.depth());
        int edge = edge(field, bx, bz, out);
        int offset = edge - BEHIND_EDGE;
        return new Site(bx + out.getStepX() * offset, bz + out.getStepZ() * offset, out, gorge.index());
    }

    /** How far from the back point along {@code out} the ground drops into the gorge (0 if it nowhere does). */
    private static int edge(IslandField field, int bx, int bz, Direction out) {
        double rim = field.column(bx - out.getStepX() * SEARCH_BACK, bz - out.getStepZ() * SEARCH_BACK).surface();
        for (int d = -SEARCH_BACK + 1; d <= SEARCH_OUT; d++) {
            if (field.column(bx + out.getStepX() * d, bz + out.getStepZ() * d).surface() <= rim - DROP) {
                return d;
            }
        }
        return 0;
    }
}
