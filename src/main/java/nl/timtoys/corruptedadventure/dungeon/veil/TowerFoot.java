package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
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

import java.util.ArrayList;
import java.util.List;

/**
 * The tower's foot (torenvoet): the engine's winding stair round the font's open well, from the font's floor up to under
 * the gatehouse. Nothing of it is built from {@code cut} up (the tower and its passage above stay as the temple made
 * them) except the holes over its top steps and the grate over the well; inside the font ({@code openFrom} to
 * {@code openTo}) its outer wall is left out, so the stair stands free in the hall. Plan coordinates.
 */
public record TowerFoot(SpiralStair stair, int cut, int openFrom, int openTo, List<BlockPos> holes, BlockPos niche)
        implements Module {
    public TowerFoot {
        holes = List.copyOf(holes);
    }

    /**
     * The stair; holes at the layer {@code cut} + 1 over the steps whose blocks lie in the three layers below it (head
     * room to climb out), only inside the gatehouse {@code room} (nobody outside it may drop in).
     */
    public static TowerFoot of(SpiralStair stair, int cut, int openFrom, int openTo, BlockPos niche, BoundingBox room) {
        int top = stair.at().apply(BlockPos.ZERO).getY();
        List<BlockPos> holes = new ArrayList<>();
        for (int x = -stair.radius(); x <= stair.radius(); x++) {
            for (int z = -stair.radius(); z <= stair.radius(); z++) {
                int bucket = stair.bucket(x, z);
                BlockPos plan = stair.at().apply(x, 0, z);
                boolean inside = plan.getX() >= room.minX() && plan.getX() <= room.maxX() && plan.getZ() >= room.minZ()
                        && plan.getZ() <= room.maxZ();
                if (bucket >= 0 && inside && under(top - cut, bucket, stair.perTurn())) {
                    holes.add(new BlockPos(plan.getX(), cut + 1, plan.getZ()));
                }
            }
        }
        holes.sort((a, b) -> a.getX() != b.getX() ? Integer.compare(a.getX(), b.getX()) : Integer.compare(a.getZ(), b.getZ()));
        return new TowerFoot(stair, cut, openFrom, openTo, holes, niche);
    }

    /** Whether a step of {@code bucket} has its block {@code first} to {@code first + 2} steps down. */
    private static boolean under(int first, int bucket, int perTurn) {
        for (int k = first; k <= first + 2; k++) {
            if (Math.floorMod(k, perTurn) == bucket) {
                return true;
            }
        }
        return false;
    }

    public BlockPos centre() {
        return stair.at().apply(BlockPos.ZERO);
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

    /** The y of the block of step {@code k}. */
    public int step(int k) {
        return centre().getY() - k;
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
        for (BlockPos hole : holes) {
            s.put(hole.getX(), hole.getY(), hole.getZ(), Voxel.AIR, 2);
        }
        // The grate over the well: the mist rises through it into the gatehouse.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                s.put(c.getX() + dx, cut + 1, c.getZ() + dz, Voxel.of(Role.RAIL, Form.PANE, net.minecraft.core.Direction.UP), 2);
            }
        }
        // The statue's niche in the outer wall: three high, one deep.
        s.fill(niche.getX(), niche.getY(), niche.getZ(), niche.getX(), niche.getY() + 2, niche.getZ(), Voxel.AIR, 2);
        s.put(niche.getX(), niche.getY() - 1, niche.getZ(), Voxel.of(Role.FLOOR_ACCENT), 2);
        s.put(niche.getX(), niche.getY() + 3, niche.getZ(), Voxel.of(Role.ARCH), 2);
    }
}
