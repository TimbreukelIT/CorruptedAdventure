package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * A level passage with open ends: walls of two layers, a chamfered ceiling, ribs (pilaster, beam) every {@code bay}
 * blocks and, if {@code niches}, a lantern in a wall niche between every second pair of ribs. Frame: {@code width}
 * (odd) and {@code height} are the clear inside, the floor block at y 0, from z 0 to {@code length} - 1.
 */
public record Corridor(Transform at, int length, int width, int height, int bay, boolean niches) implements Module {
    public Corridor {
        if (width % 2 == 0 || height < 2 || length < 1) {
            throw new IllegalArgumentException("Corridor too small or even: " + length + "x" + width + "x" + height);
        }
    }

    public BoundingBox frame() {
        int half = width / 2 + Rooms.WALL;
        return new BoundingBox(-half, 0, 0, half, height + 1, length - 1);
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
        int inner = width / 2;
        int[] ribs = Rooms.ribs(0, length - 1, bay);
        for (int z = box.minZ(); z <= box.maxZ(); z++) {
            boolean rib = Rooms.isRib(ribs, z);
            for (int x = box.minX(); x <= box.maxX(); x++) {
                for (int y = box.minY(); y <= box.maxY(); y++) {
                    if (Math.abs(x) > inner) {
                        boolean face = Math.abs(x) == inner + 1 && y >= 1 && y <= height;
                        s.put(x, y, z, face && rib ? Role.PILLAR : Role.WALL);
                    } else if (y == 0) {
                        s.put(x, y, z, x == 0 && width >= 3 ? Role.FLOOR_ACCENT : Role.FLOOR);
                    } else if (y == height + 1) {
                        s.put(x, y, z, rib ? Role.ARCH : Role.CEILING);
                    } else if (y == height && Math.abs(x) == inner && width >= 3) {
                        s.put(x, y, z, rib ? Role.ARCH : Role.WALL_TRIM, Form.STAIR_TOP, x > 0 ? Direction.EAST : Direction.WEST);
                    }
                }
            }
        }
        if (niches && height >= 4) {
            for (int i = 1; i < ribs.length; i += 2) {
                int z = (ribs[i - 1] + ribs[i]) / 2;
                int side = (i / 2) % 2 == 0 ? inner + 1 : -(inner + 1);
                s.put(side, 2, z, Voxel.of(Role.LIGHT));
                s.put(side, 3, z, Voxel.AIR);
            }
        }
    }
}
