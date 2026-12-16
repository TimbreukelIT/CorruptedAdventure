package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.SpiralStair;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * The tower's foot (torenvoet): the engine's winding stair round the font's open well, from the font's floor up to a
 * landing under the gatehouse floor, and from there a short straight flight north into the gatehouse's east end. Nothing
 * of the winding stair is built above {@code cut} (the tower and its passage above stay as the temple made them); the
 * flight comes up through the gatehouse floor (holes over its lower steps, its top step in the floor's own layer; the
 * landing's corner beside its first step is closed with the parapet), and a grate covers the well. Inside the font
 * ({@code openFrom} to {@code openTo}) the stair's outer wall is left out, so it stands free in the hall. Plan
 * coordinates.
 *
 * @param stair     the winding stair; its top floor is the landing the flight starts from
 * @param cut       the highest layer of the winding stair; the gatehouse floor lies on the next one
 * @param flightX0  the flight's west column
 * @param flightX1  its east column
 * @param flightTop the z of its top step, in the gatehouse floor's layer; the lower ones follow to +z
 * @param niche     the statue's niche in the outer wall: its lowest free block
 */
public record TowerFoot(SpiralStair stair, int cut, int openFrom, int openTo, int flightX0, int flightX1, int flightTop,
                        BlockPos niche) implements Module {
    public BlockPos centre() {
        return stair.at().apply(BlockPos.ZERO);
    }

    /** The walking level of the landing at the stair's head. */
    public int landing() {
        return centre().getY() + 1;
    }

    /** How many steps the flight climbs from the landing to the gatehouse floor. */
    public int risers() {
        return cut + 2 - landing();
    }

    @Override
    public BoundingBox bounds() {
        BoundingBox b = stair.bounds();
        return new BoundingBox(b.minX(), b.minY(), b.minZ(), b.maxX(), cut + 1, b.maxZ());
    }

    public Shape shape() {
        BlockPos c = centre();
        return new Shape.Cylinder(c.getX(), c.getZ(), stair.radius() + 0.5, stair.bounds().minY(), cut);
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        BlockPos c = centre();
        double ring = stair.radius() - 1.5;
        RoleBuffer.Sink clipped = new RoleBuffer.Sink() {
            @Override
            public void put(int x, int y, int z, Voxel v, int priority) {
                if (y > cut) {
                    return;
                }
                if (y > openFrom && y <= openTo) {
                    int dx = x - c.getX();
                    int dz = z - c.getZ();
                    if (Math.sqrt(dx * dx + dz * dz) > ring && (v.role() == Role.WALL || v.role() == Role.LIGHT)) {
                        return;
                    }
                }
                sink.put(x, y, z, v, priority);
            }

            @Override
            public Voxel get(int x, int y, int z) {
                return sink.get(x, y, z);
            }
        };
        stair.emit(clipped, ctx);
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        flight(s);
        // The grate over the well: the mist rises through it into the gatehouse.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                s.put(c.getX() + dx, cut + 1, c.getZ() + dz, Voxel.of(Role.RAIL, Form.PANE, Direction.UP), 2);
            }
        }
        // The statue's niche in the outer wall: three high, one deep.
        s.fill(niche.getX(), niche.getY(), niche.getZ(), niche.getX(), niche.getY() + 2, niche.getZ(), Voxel.AIR, 2);
        s.put(niche.getX(), niche.getY() - 1, niche.getZ(), Voxel.of(Role.FLOOR_ACCENT), 2);
        s.put(niche.getX(), niche.getY() + 3, niche.getZ(), Voxel.of(Role.ARCH), 2);
    }

    /**
     * Up from the landing north into the gatehouse, one step per block on masonry down to the landing's floor; the
     * gatehouse floor is opened over every step below its layer, and the masonry over the landing at the flight's foot:
     * whoever steps up half a block needs the third block over the landing free.
     */
    private void flight(FrameSink s) {
        int floor = landing() - 1;
        int risers = risers();
        int foot = flightTop + risers;
        s.fill(flightX0, landing(), foot, flightX1, cut + 1, foot, Voxel.AIR, 2);
        for (int k = 1; k <= risers; k++) {
            int z = flightTop + risers - k;
            int y = floor + k;
            s.fill(flightX0, floor, z, flightX1, y - 1, z, Voxel.of(Role.STAIR), 2);
            s.fill(flightX0, y, z, flightX1, y, z, Voxel.of(Role.STAIR, Form.STAIR, Direction.NORTH), 2);
            s.fill(flightX0, y + 1, z, flightX1, cut + 1, z, Voxel.AIR, 2);
        }
        // The landing's corner beside the first step lies under the gatehouse floor, with no room to step up from
        // there: the well's parapet goes on to the flight.
        int first = foot - 1;
        if (!s.get(flightX0 - 1, landing(), first).isFullSolid()) {
            s.put(flightX0 - 1, landing(), first, Voxel.of(Role.RAIL, Form.WALL, Direction.UP), 2);
        }
    }
}
