package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.style.Role;

/**
 * An upright shaft, open at top and bottom: only its walls of two layers, with a ring of trim every eight blocks up.
 * Frame: the clear inside {@code width} (x, odd) by {@code depth} (z, odd) round x 0, z 0, from y 0 to
 * {@code height} - 1.
 */
public record Shaft(Transform at, int width, int depth, int height) implements Module {
    private static final int TRIM_EVERY = 8;

    public Shaft {
        if (width % 2 == 0 || depth % 2 == 0 || height < 2) {
            throw new IllegalArgumentException("Shaft even or too low: " + width + "x" + depth + "x" + height);
        }
    }

    public BoundingBox frame() {
        int hx = width / 2 + Rooms.WALL;
        int hz = depth / 2 + Rooms.WALL;
        return new BoundingBox(-hx, 0, -hz, hx, height - 1, hz);
    }

    @Override
    public BoundingBox bounds() {
        return at.apply(frame());
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, at, ctx);
        BoundingBox box = s.clip(frame());
        if (box == null) {
            return;
        }
        int hx = width / 2;
        int hz = depth / 2;
        for (int y = box.minY(); y <= box.maxY(); y++) {
            boolean trim = y % TRIM_EVERY == TRIM_EVERY - 1;
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int z = box.minZ(); z <= box.maxZ(); z++) {
                    int out = Math.max(Math.abs(x) - hx, Math.abs(z) - hz);
                    if (out > 0) {
                        s.put(x, y, z, trim && out == 1 ? Role.WALL_TRIM : Role.WALL);
                    }
                }
            }
        }
    }
}
