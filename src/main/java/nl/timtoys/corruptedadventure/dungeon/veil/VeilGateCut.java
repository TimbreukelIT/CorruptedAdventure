package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterBlocks;

/**
 * The Veil Gate (Sluierpoort): a third gate of the arena, cut through the gallery and the -x wall, framed, its grille
 * down; the buttress before it is taken away down to the ground. Plan coordinates.
 *
 * @param gate    the grille's box in the wall
 * @param gallery how far into the court the way is cleared (the gallery's inner x)
 * @param outside how far out the buttress in front is taken away
 * @param stair   the bank stair's box: it clears its own way there, and the cut's air (above the stair's priority)
 *                must not take its treads
 */
public record VeilGateCut(BoundingBox gate, int gallery, int outside, BoundingBox stair) implements Module {
    @Override
    public BoundingBox bounds() {
        return new BoundingBox(outside, gate.minY(), gate.minZ() - 1, gallery, gate.maxY() + 10, gate.maxZ() + 1);
    }

    public Shape shape() {
        return new Shape.Box(new BoundingBox(gate.maxX() + 1, gate.minY(), gate.minZ(), gallery, gate.maxY(), gate.maxZ()));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        int x = gate.minX();
        s.fill(x, gate.minY(), gate.minZ(), x, gate.maxY(), gate.maxZ(), Voxel.of(Role.MECHANISM, Form.PANE, Direction.UP), 2);
        for (int z = gate.minZ() - 1; z <= gate.maxZ() + 1; z++) {
            boolean jamb = z < gate.minZ() || z > gate.maxZ();
            for (int y = gate.minY(); y <= gate.maxY() + 1; y++) {
                if (jamb || y == gate.maxY() + 1) {
                    s.put(x, y, z, Voxel.of(Role.ARCH), 2);
                }
            }
        }
        s.put(x, gate.maxY() + 1, (gate.minZ() + gate.maxZ()) / 2, Voxel.of(Role.WALL_TRIM), 3);
        // The buttress that stood in front of the wall here.
        for (int bx = outside; bx < x; bx++) {
            for (int z = gate.minZ(); z <= gate.maxZ(); z++) {
                for (int y = gate.minY(); y <= gate.maxY() + 10; y++) {
                    BlockState temple = VeilCloisterBlocks.stateAt(bx, y, z);
                    if (temple != null && !temple.isAir() && !stair.isInside(bx, y, z)) {
                        s.put(bx, y, z, Voxel.AIR, 1);
                    }
                }
            }
        }
    }
}
