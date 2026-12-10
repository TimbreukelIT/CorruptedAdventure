package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;

import java.util.ArrayList;
import java.util.List;

/**
 * The underground of a dungeon as world boxes: where the features of neighbouring chunks must not start, because they
 * would write into it after the dungeon was built (lakes, springs, geodes, dripstone, monster rooms, fossils). Pure.
 */
public final class GuardVolumes {
    /**
     * The rock shell round what the elements build (ShellPass, D1): 2 blocks, 3 for a shell block below local y
     * {@link #DEEP_SHELL_BELOW}, so air below local y -9 has 3 all round, upwards too.
     */
    public static final int SHELL = 2;
    public static final int SHELL_DEEP = 3;
    public static final int DEEP_SHELL_BELOW = -9 + SHELL_DEEP;
    /** Round an element: the deepest shell and the block its connections may set beyond it (as D1's guardVolumes). */
    public static final int ROUND = SHELL_DEEP + 1;
    /** How far a feature reaches from its origin: at most 3 x 3 chunks wide, and less high. */
    public static final int MARGIN = 16;
    public static final int MARGIN_Y = 8;

    private GuardVolumes() {
    }

    /**
     * One world box per underground element: its shape and everything its module builds, plus {@link #ROUND} all
     * round. Surface elements meet the land by design and are left out.
     */
    public static List<BoundingBox> of(DungeonPlan plan) {
        List<BoundingBox> out = new ArrayList<>();
        for (Element element : plan.elements()) {
            if (element.surface()) {
                continue;
            }
            BoundingBox local = element.shape().bounds();
            if (element.module() != null) {
                local = union(local, element.module().bounds());
            }
            out.add(plan.site().world(local.inflatedBy(ROUND)));
        }
        return out;
    }

    /**
     * The boxes grown by a margin, without the boxes that lie inside another and with every pair merged whose
     * enclosing box covers nothing more than the two do together.
     */
    public static List<BoundingBox> grown(List<BoundingBox> boxes, int sideways, int vertical) {
        List<BoundingBox> out = new ArrayList<>(boxes.size());
        for (BoundingBox box : boxes) {
            out.add(box.inflatedBy(sideways, vertical, sideways));
        }
        return merged(out);
    }

    static List<BoundingBox> merged(List<BoundingBox> boxes) {
        List<BoundingBox> out = new ArrayList<>(boxes);
        boolean changed = true;
        while (changed) {
            changed = false;
            search:
            for (int i = 0; i < out.size(); i++) {
                for (int j = 0; j < out.size(); j++) {
                    if (i == j) {
                        continue;
                    }
                    BoundingBox a = out.get(i);
                    BoundingBox b = out.get(j);
                    BoundingBox both = union(a, b);
                    if (volume(both) == volume(a) + volume(b) - overlap(a, b)) {
                        out.set(Math.min(i, j), both);
                        out.remove(Math.max(i, j));
                        changed = true;
                        break search;
                    }
                }
            }
        }
        return List.copyOf(out);
    }

    static BoundingBox union(BoundingBox a, BoundingBox b) {
        return new BoundingBox(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
                Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
    }

    static long volume(BoundingBox box) {
        return (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
    }

    private static long overlap(BoundingBox a, BoundingBox b) {
        long x = Math.min(a.maxX(), b.maxX()) - Math.max(a.minX(), b.minX()) + 1;
        long y = Math.min(a.maxY(), b.maxY()) - Math.max(a.minY(), b.minY()) + 1;
        long z = Math.min(a.maxZ(), b.maxZ()) - Math.max(a.minZ(), b.minZ()) + 1;
        return x > 0 && y > 0 && z > 0 ? x * y * z : 0;
    }
}
