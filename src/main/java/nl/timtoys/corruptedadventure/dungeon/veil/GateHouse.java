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
 * The gatehouse (poorthuis) in the foot of the bell tower: the gate passage widened into a room between the inner gate
 * (the arena's front gate) and the portcullis, which the generator puts down closed. The tower's masonry round it and its
 * floor stay as the temple built them. Plan coordinates.
 */
public record GateHouse(BoundingBox room, BoundingBox portcullis) implements Module {
    @Override
    public BoundingBox bounds() {
        return new BoundingBox(room.minX(), room.minY(), room.minZ(), room.maxX(), Math.max(room.maxY(), portcullis.maxY()),
                Math.max(room.maxZ(), portcullis.maxZ()));
    }

    public Shape shape() {
        return new Shape.Box(room);
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        s.fill(portcullis.minX(), portcullis.minY(), portcullis.minZ(), portcullis.maxX(), portcullis.maxY(),
                portcullis.maxZ(), Voxel.of(Role.MECHANISM, Form.PANE, Direction.UP), 2);
        // Corbels under the room's flat ceiling where it is wider than the passage.
        for (int x : new int[]{room.minX(), room.maxX()}) {
            for (int z = room.minZ(); z <= room.maxZ(); z++) {
                s.put(x, room.maxY(), z, Voxel.of(Role.WALL_TRIM, Form.STAIR_TOP, x < 0 ? Direction.WEST : Direction.EAST), 1);
            }
        }
    }
}
