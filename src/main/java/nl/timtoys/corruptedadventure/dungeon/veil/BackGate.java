package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.Direction;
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

/**
 * The back gate, shut for good: a rusted grille in it and the rubble of the gate tower heaped against it outside, so the
 * arena is entered from the dungeon alone. Plan coordinates; the gate's wall faces -z.
 *
 * @param gate  the grille's box in the wall
 * @param reach how far out the heap runs
 */
public record BackGate(BoundingBox gate, int reach) implements Module {
    @Override
    public BoundingBox bounds() {
        return new BoundingBox(gate.minX() - 3, gate.minY() - 1, gate.minZ() - reach, gate.maxX() + 3, gate.maxY(), gate.maxZ());
    }

    public Shape shape() {
        return new Shape.Box(gate);
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        BoundingBox box = s.clip(bounds());
        if (box == null) {
            return;
        }
        s.fill(gate.minX(), gate.minY(), gate.minZ(), gate.maxX(), gate.maxY(), gate.maxZ(),
                Voxel.of(Role.RAIL, Form.PANE, Direction.UP), 0);
        int middle = (gate.minX() + gate.maxX()) / 2;
        for (int x = box.minX(); x <= box.maxX(); x++) {
            for (int z = box.minZ(); z < gate.minZ(); z++) {
                int out = gate.minZ() - z;
                double across = Math.abs(x - middle) / (gate.getXSpan() / 2.0 + 3.0);
                int top = gate.minY() + (int) Math.round((gate.getYSpan() - 1) * (1.0 - across * across) - (out - 1) * 0.9);
                s.fill(x, gate.minY() - 1, z, x, Math.min(top, gate.maxY()), z, Voxel.of(Role.RUBBLE), 0);
            }
        }
    }
}
