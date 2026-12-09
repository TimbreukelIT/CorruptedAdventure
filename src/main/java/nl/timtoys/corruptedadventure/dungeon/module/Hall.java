package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;

/**
 * A hall with a flat ceiling. Frame: centred on x, the floor block at y 0, from z 0 forward; {@code width} (odd),
 * {@code length} and {@code height} are outer sizes, walls and ceiling included.
 */
public record Hall(Transform at, int width, int length, int height, int bay) implements Module {
    public Hall {
        if (width % 2 == 0 || width < 2 * Rooms.WALL + 3 || length < 2 * Rooms.WALL + 3 || height < 5) {
            throw new IllegalArgumentException("Hall too small or even: " + width + "x" + length + "x" + height);
        }
    }

    /** The frame box, before the transform. */
    public BoundingBox frame() {
        return new BoundingBox(-width / 2, 0, 0, width / 2, height - 1, length - 1);
    }

    @Override
    public BoundingBox bounds() {
        return at.apply(frame());
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        int ceiling = height - 2;
        Rooms.emit(new FrameSink(sink, at, ctx), width / 2, length, height - 1, x -> ceiling, ceiling - 1, bay);
    }
}
