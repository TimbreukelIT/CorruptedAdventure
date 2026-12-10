package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * Wraps everything the elements put in rock: every voxel nothing was put in that lies within {@value #THICK} blocks
 * (Chebyshev; {@value #THICK_DEEP} round air below local y {@value #DEEP}) of one becomes shell. The writer only fills shell
 * where the world has no solid ground (a cave, a pocket of water or lava) and only below the natural surface, so
 * fluid behind it touches stone and never flows in. An explicit {@link Role#KEEP} (priority 1 or more) is a shield: no
 * shell on it, and none grows from it.
 */
final class ShellPass implements Pass {
    static final int THICK = 2;
    static final int THICK_DEEP = 3;
    static final int DEEP = -9;
    private static final int FAR = THICK_DEEP + 1;

    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        BoundingBox area = b.area();
        int sx = area.getXSpan();
        int sy = area.getYSpan();
        int sz = area.getZSpan();
        byte[] d = new byte[sx * sy * sz];
        // along x: the distance to the nearest filled voxel in the row
        for (int y = 0; y < sy; y++) {
            for (int z = 0; z < sz; z++) {
                int row = (y * sz + z) * sx;
                int last = FAR;
                for (int x = 0; x < sx; x++) {
                    last = seeds(b, area.minX() + x, area.minY() + y, area.minZ() + z) ? 0 : Math.min(FAR, last + 1);
                    d[row + x] = (byte) last;
                }
                last = FAR;
                for (int x = sx - 1; x >= 0; x--) {
                    last = Math.min(d[row + x], Math.min(FAR, last + 1));
                    d[row + x] = (byte) last;
                }
            }
        }
        d = along(d, sx, sy, sz, sx, sz);          // z: stride sx, length sz
        d = along(d, sx, sy, sz, sx * sz, sy);     // y: stride sx * sz, length sy
        Voxel shell = Voxel.of(Role.SHELL);
        for (int y = 0; y < sy; y++) {
            // deep air needs three layers all round, also above it: thick wherever a deep voxel could be in reach
            int thick = area.minY() + y < DEEP + THICK_DEEP ? THICK_DEEP : THICK;
            for (int z = 0; z < sz; z++) {
                for (int x = 0; x < sx; x++) {
                    int dist = d[(y * sz + z) * sx + x];
                    if (dist > 0 && dist <= thick) {
                        b.put(area.minX() + x, area.minY() + y, area.minZ() + z, shell, 0);
                    }
                }
            }
        }
    }

    /**
     * Whether shell grows round this voxel: anything an element put, except an explicit {@link Role#KEEP}. That one
     * shields (a blueprint puts it over the temple's own rooms next to its parts, D5): no shell on it, none from it.
     */
    private static boolean seeds(RoleBuffer b, int x, int y, int z) {
        return b.isSet(x, y, z) && b.get(x, y, z).role() != Role.KEEP;
    }

    /** One more axis of the Chebyshev distance: the min over k of max(|k|, the distance so far k further along). */
    private static byte[] along(byte[] d, int sx, int sy, int sz, int stride, int length) {
        byte[] out = new byte[d.length];
        for (int i = 0; i < d.length; i++) {
            int pos = (i / stride) % length;
            int best = d[i];
            for (int k = 1; k < best && k <= FAR; k++) {
                if (pos - k >= 0) {
                    best = Math.min(best, Math.max(k, d[i - k * stride]));
                }
                if (pos + k < length) {
                    best = Math.min(best, Math.max(k, d[i + k * stride]));
                }
            }
            out[i] = (byte) best;
        }
        return out;
    }
}
