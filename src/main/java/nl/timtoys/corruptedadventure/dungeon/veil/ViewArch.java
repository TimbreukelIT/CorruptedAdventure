package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.SurfaceModule;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.module.Treads;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;
import nl.timtoys.corruptedadventure.temple.blend.TempleBlend;

/**
 * The way out (uitgang): a lone arch on a low ridge west of the bank stair, the path climbing up through it and down
 * again on the far side, where ring 2 lies open below. A paved crest between two flights of {@link #RAMP} steps; the land
 * is shaped up to them (the ridge itself is the blend). The arch spans z, the path runs along x. Plan coordinates.
 *
 * @param x    the arch's middle
 * @param z    the path's middle
 * @param base the land's first free layer there (the feet at both feet of the ridge)
 */
public record ViewArch(int x, int z, int base) implements SurfaceModule {
    /** The paved crest, either side of the arch along x and across. */
    static final int CREST_HALF_X = 4;
    static final int CREST_HALF_Z = 6;
    static final int RISE = 6;
    static final int RAMP = RISE;
    static final int PATH_HALF = 1;
    /** The opening: 7 wide, 10 high in the middle. */
    static final int INNER_HALF = 3;
    static final int CLEAR = 10;
    static final int PIER = 2;

    public int top() {
        return base + RISE;
    }

    /** The far foot of the ridge, where the way goes on into ring 2. */
    public int westFoot() {
        return x - CREST_HALF_X - RAMP - 1;
    }

    public int eastFoot() {
        return x + CREST_HALF_X + RAMP + 1;
    }

    @Override
    public BoundingBox bounds() {
        return new BoundingBox(westFoot(), base - 3, z - CREST_HALF_Z, eastFoot(), top() + CLEAR + 2, z + CREST_HALF_Z);
    }

    public Shape shape() {
        // Only the way through is cut: the crest, the ramps and the arch stand on what they fill themselves.
        return new Shape.Box(new BoundingBox(westFoot(), base, z - PATH_HALF, eastFoot(), top() + CLEAR - 1, z + PATH_HALF));
    }

    /** The feet on column {@code px} of the path: up the east ramp, level over the crest, down the west one. */
    public int feet(int px) {
        int out = Math.abs(px - x) - CREST_HALF_X;
        return out <= 0 ? top() : Math.max(base, top() - out);
    }

    @Override
    public Footprint blendFootprint() {
        return Footprint.box(x - CREST_HALF_X - RAMP, z - CREST_HALF_Z, x + CREST_HALF_X + RAMP, z + CREST_HALF_Z);
    }

    @Override
    public TempleBlend.Edge blendEdge() {
        return (px, pz) -> feet(Math.max(x - CREST_HALF_X - RAMP, Math.min(x + CREST_HALF_X + RAMP, px)));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        for (int px = x - CREST_HALF_X - RAMP; px <= x + CREST_HALF_X + RAMP; px++) {
            int f = feet(px);
            boolean crest = Math.abs(px - x) <= CREST_HALF_X;
            for (int pz = z - CREST_HALF_Z; pz <= z + CREST_HALF_Z; pz++) {
                boolean path = Math.abs(pz - z) <= PATH_HALF;
                if (!crest && !path) {
                    continue;
                }
                // The ridge's core: masonry down into the land, so nothing of it hangs.
                s.fill(px, base - 3, pz, px, f - 2, pz, Voxel.of(Role.WALL), 0);
                Voxel flat = crest ? Voxel.of(Math.abs(pz - z) <= INNER_HALF ? Role.FLOOR : Role.FLOOR_ACCENT)
                        : Voxel.of(Role.STAIR);
                // Up the east ramp is west: the step is the column higher than its east neighbour (and down the west
                // ramp, higher than its west one); off the path the crest is level.
                Voxel top = path ? Treads.at(feet(px + 1), f, feet(px - 1), Direction.WEST, flat) : flat;
                s.put(px, f - 1, pz, top);
                s.fill(px, f, pz, px, f + 3, pz, Voxel.AIR, 0);
            }
        }
        arch(s);
    }

    /** Two piers and a round arch over the path, a keystone in its crown. */
    private void arch(FrameSink s) {
        int t = top();
        for (int side = -1; side <= 1; side += 2) {
            int inner = z + side * (INNER_HALF + 1);
            int outer = z + side * (INNER_HALF + PIER);
            for (int pz = Math.min(inner, outer); pz <= Math.max(inner, outer); pz++) {
                for (int px = x - 1; px <= x + 1; px++) {
                    s.put(px, t - 1, pz, Voxel.of(Role.FLOOR_ACCENT), 1);
                    s.fill(px, t, pz, px, t + CLEAR - 1, pz, Voxel.of(Role.PILLAR), 1);
                }
            }
        }
        double radius = INNER_HALF + 0.5;
        int springing = t + CLEAR - 4;
        for (int pz = z - INNER_HALF - PIER; pz <= z + INNER_HALF + PIER; pz++) {
            double d = Math.abs(pz - z);
            int intrados = d <= radius ? springing + (int) Math.round(Math.sqrt(radius * radius - d * d)) : springing;
            for (int px = x - 1; px <= x + 1; px++) {
                if (Math.abs(pz - z) <= INNER_HALF) {
                    s.fill(px, t, pz, px, intrados - 1, pz, Voxel.AIR, 1);
                }
                s.fill(px, Math.max(intrados, springing), pz, px, t + CLEAR + 1, pz, Voxel.of(Role.ARCH), 1);
            }
        }
        s.put(x, t + CLEAR + 1, z, Voxel.of(Role.WALL_TRIM), 2);
        // A cornice cap along the top.
        for (int pz = z - INNER_HALF - PIER; pz <= z + INNER_HALF + PIER; pz++) {
            s.put(x - 1, t + CLEAR + 2, pz, Voxel.of(Role.WALL_TRIM, Form.SLAB, Direction.UP), 1);
            s.put(x + 1, t + CLEAR + 2, pz, Voxel.of(Role.WALL_TRIM, Form.SLAB, Direction.UP), 1);
        }
    }
}
