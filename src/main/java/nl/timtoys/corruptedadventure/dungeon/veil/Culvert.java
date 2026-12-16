package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.module.Treads;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.List;

/**
 * The culvert's mouth (duiker): an open flight down out of the gully bed, a squat arched portal, a short vaulted tunnel
 * going on down towards the temple, and the landing under the forecourt where it turns west to the long flight. One step
 * down per block, a step every block of z. Plan coordinates; the gully runs along z, the temple lies to -z.
 *
 * @param middleX  the middle of the five steps across
 * @param mouthZ   the top step, level with the bed beyond it
 * @param bed      the y of the top step's block
 * @param kerb     the y of the bed's top block beside the open steps: their cheek walls end flush with it under a
 *                 slab, a step above it has its cheek at its own height
 * @param openSteps how many steps lie open to the sky before the portal
 * @param steps    all steps, the last one level with the landing
 * @param landing  the landing's free room (minY its walking level)
 */
public record Culvert(int middleX, int mouthZ, int bed, int kerb, int openSteps, int steps, BoundingBox landing)
        implements Module {
    static final int HALF = 2;
    static final int WALL = 2;
    static final int HEADROOM = 4;

    public int portalZ() {
        return mouthZ - openSteps;
    }

    public int lastZ() {
        return mouthZ - steps + 1;
    }

    /** The y of the block of the step at {@code z}. */
    public int step(int z) {
        return bed - (mouthZ - z);
    }

    @Override
    public BoundingBox bounds() {
        int x0 = Math.min(middleX - HALF - WALL, landing.minX() - WALL);
        int x1 = Math.max(middleX + HALF + WALL, landing.maxX() + WALL);
        return new BoundingBox(x0, landing.minY() - 1, landing.minZ() - WALL, x1, Math.max(bed + 3, portalTop()), mouthZ);
    }

    public Shape shape() {
        int x0 = middleX - HALF - WALL;
        int x1 = middleX + HALF + WALL;
        // The open steps up to the bed and the slab on their walls: what stands above them is the gully's air anyway.
        Shape ramp = new Shape.Prism(new net.minecraft.core.BlockPos(middleX, step(portalZ() + 1), portalZ() + 1),
                Direction.SOUTH, openSteps, x1 - x0 + 1, Math.max(HEADROOM, openSteps + 1), openSteps - 1);
        Shape tunnel = new Shape.Prism(new net.minecraft.core.BlockPos(middleX, step(lastZ()), lastZ()), Direction.SOUTH,
                portalZ() - lastZ() + 1, 2 * (HALF + WALL) + 1, HEADROOM + 2, step(portalZ()) - step(lastZ()));
        Shape hall = new Shape.Box(new BoundingBox(landing.minX() - WALL, landing.minY() - 1, landing.minZ() - WALL,
                landing.maxX() + WALL, landing.maxY() + 1, landing.maxZ() + 1));
        return new Shape.Union(List.of(ramp, tunnel, hall));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        landing(s);
        for (int z = lastZ(); z <= mouthZ; z++) {
            boolean open = z > portalZ();
            int y = step(z);
            for (int x = middleX - HALF - WALL; x <= middleX + HALF + WALL; x++) {
                boolean wall = Math.abs(x - middleX) > HALF;
                if (open) {
                    if (wall) {
                        int cheek = Math.max(kerb, y);
                        s.fill(x, y, z, x, cheek, z, Voxel.of(Role.WALL), 1);
                        s.put(x, cheek + 1, z, Voxel.of(Role.WALL_TRIM, Form.SLAB, Direction.UP), 1);
                    } else {
                        s.put(x, y, z, tread(z), 1);
                    }
                    continue;
                }
                int ceiling = y + HEADROOM + 1;
                if (wall) {
                    s.fill(x, y, z, x, ceiling, z, Voxel.of(Role.WALL), 1);
                } else {
                    s.put(x, y, z, tread(z), 1);
                    s.put(x, ceiling, z, z % 3 == 0 ? Role.ARCH : Role.CEILING);
                }
            }
            if (!open && z % 3 == 0) {
                for (int x : new int[]{middleX - HALF - 1, middleX + HALF + 1}) {
                    s.fill(x, y + 1, z, x, y + HEADROOM, z, Voxel.of(Role.PILLAR), 1);
                }
            }
        }
        portal(s);
    }

    /** Up is south; the bed beyond the mouth and the landing below the last step are level with their ends. */
    private Voxel tread(int z) {
        int feet = step(z) + 1;
        return Treads.at(z == lastZ() ? feet : feet - 1, feet, z == mouthZ ? feet : feet + 1, Direction.SOUTH,
                Voxel.of(Role.FLOOR_ACCENT));
    }

    /** The highest block of the portal's face: its opening, the lintel and a course with its slab. */
    private int portalTop() {
        return step(portalZ()) + HEADROOM + 2;
    }

    /** The portal's face looking up the gully: jambs, a lintel with its corners, a course of masonry above. */
    private void portal(FrameSink s) {
        int z = portalZ();
        int y = step(z);
        int top = portalTop();
        for (int x = middleX - HALF - WALL; x <= middleX + HALF + WALL; x++) {
            int dx = Math.abs(x - middleX);
            for (int h = y; h <= top; h++) {
                boolean opening = dx <= HALF && h > y && h <= y + HEADROOM;
                if (opening) {
                    if (h == y + HEADROOM && dx == HALF) {
                        s.put(x, h, z, Voxel.of(Role.ARCH, Form.STAIR_TOP, x < middleX ? Direction.WEST : Direction.EAST), 3);
                    } else {
                        s.put(x, h, z, Voxel.AIR, 3);
                    }
                } else if (dx == HALF + 1 && h > y && h <= y + HEADROOM + 1 || dx <= HALF + 1 && h == y + HEADROOM + 1) {
                    s.put(x, h, z, Voxel.of(Role.ARCH), 3);
                } else if (h == top) {
                    s.put(x, h, z, Voxel.of(Role.WALL_TRIM, Form.SLAB, Direction.UP), 3);
                } else if (h > y) {
                    s.put(x, h, z, Voxel.of(Role.WALL), 3);
                }
            }
        }
    }

    private void landing(FrameSink s) {
        int floor = landing.minY() - 1;
        int ceiling = landing.maxY() + 1;
        for (int x = landing.minX() - WALL; x <= landing.maxX() + WALL; x++) {
            for (int z = landing.minZ() - WALL; z <= landing.maxZ() + WALL; z++) {
                boolean inside = x >= landing.minX() && x <= landing.maxX() && z >= landing.minZ() && z <= landing.maxZ();
                if (!inside) {
                    // Open where the tunnel comes in: its own steps and ceiling.
                    if (z <= landing.maxZ() || Math.abs(x - middleX) > HALF) {
                        s.fill(x, floor, z, x, ceiling, z, Voxel.of(Role.WALL), 0);
                    }
                    continue;
                }
                boolean border = x == landing.minX() || x == landing.maxX() || z == landing.minZ() || z == landing.maxZ();
                s.put(x, floor, z, border ? Role.FLOOR_ACCENT : Role.FLOOR);
                s.put(x, ceiling, z, (x - landing.minX()) % 4 == 1 ? Role.ARCH : Role.CEILING);
            }
        }
        s.put((landing.minX() + landing.maxX()) / 2, landing.maxY(), (landing.minZ() + landing.maxZ()) / 2,
                Voxel.of(Role.LIGHT, Form.FULL, Direction.DOWN), 1);
    }
}
