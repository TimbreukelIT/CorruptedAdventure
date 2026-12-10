package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.ArrayList;
import java.util.List;

/**
 * Explicit "keep" over the temple's own rooms next to the dungeon's parts in it (the gate passage, the gallery behind the
 * gates): the engine puts rock in a cave round a dungeon below the ground, and under the cloister's roofs and tower the
 * temple's air would count as such. Every real part wins over it. Plan coordinates.
 */
public record TempleShield(List<BoundingBox> boxes) implements Module {
    public TempleShield {
        boxes = List.copyOf(boxes);
    }

    @Override
    public BoundingBox bounds() {
        return BoundingBox.encapsulatingBoxes(boxes).orElseThrow();
    }

    public Shape shape() {
        List<Shape> parts = new ArrayList<>();
        boxes.forEach(box -> parts.add(new Shape.Box(box)));
        return new Shape.Union(parts);
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        for (BoundingBox box : boxes) {
            s.fill(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(), Voxel.KEEP, 0);
        }
    }
}
