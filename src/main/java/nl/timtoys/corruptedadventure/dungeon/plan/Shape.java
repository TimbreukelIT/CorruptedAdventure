package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/** A volume of blocks in a plan's local coordinates: what an element takes out of the rock. Immutable and pure. */
public sealed interface Shape permits Shape.Box, Shape.Cylinder, Shape.Prism, Shape.Union {
    boolean contains(int x, int y, int z);

    /** The smallest box holding every block of the shape. */
    BoundingBox bounds();

    /** An inclusive box. */
    record Box(BoundingBox box) implements Shape {
        @Override
        public boolean contains(int x, int y, int z) {
            return box.isInside(x, y, z);
        }

        @Override
        public BoundingBox bounds() {
            return box;
        }
    }

    /** An upright cylinder round the middle of block (centreX, centreZ), from minY to maxY inclusive. */
    record Cylinder(int centreX, int centreZ, double radius, int minY, int maxY) implements Shape {
        @Override
        public boolean contains(int x, int y, int z) {
            int dx = x - centreX;
            int dz = z - centreZ;
            return y >= minY && y <= maxY && dx * dx + dz * dz <= radius * radius;
        }

        @Override
        public BoundingBox bounds() {
            int r = (int) Math.floor(radius);
            return new BoundingBox(centreX - r, minY, centreZ - r, centreX + r, maxY, centreZ + r);
        }
    }

    /**
     * A tunnel that climbs (or with a negative {@code rise}, falls) as it goes: {@code length} cross-sections of
     * {@code width} by {@code height} along a horizontal {@code along}. Section i starts at {@code start} moved i
     * blocks along and {@code floorDiv(i * rise, length - 1)} blocks up, so the last section starts {@code rise} above
     * the first; {@code start} is the bottom middle of section 0 (for an even width the middle is the block left of the
     * centre line, looking along).
     */
    record Prism(BlockPos start, Direction along, int length, int width, int height, int rise) implements Shape {
        public Prism {
            if (along.getAxis().isVertical() || length < 1 || width < 1 || height < 1) {
                throw new IllegalArgumentException("A prism runs sideways and has a size: " + along + " " + length
                        + "x" + width + "x" + height);
            }
        }

        /** The bottom y of section {@code i}. */
        public int base(int i) {
            return length == 1 ? start.getY() : start.getY() + Math.floorDiv(i * rise, length - 1);
        }

        @Override
        public boolean contains(int x, int y, int z) {
            int dx = x - start.getX();
            int dz = z - start.getZ();
            int i = dx * along.getStepX() + dz * along.getStepZ();
            if (i < 0 || i >= length) {
                return false;
            }
            Direction right = along.getClockWise();
            int across = dx * right.getStepX() + dz * right.getStepZ();
            int left = (width - 1) / 2;
            if (across < -left || across > width - 1 - left) {
                return false;
            }
            int base = base(i);
            return y >= base && y < base + height;
        }

        @Override
        public BoundingBox bounds() {
            Direction right = along.getClockWise();
            int left = (width - 1) / 2;
            BlockPos a = start.relative(right, -left);
            BlockPos b = start.relative(along, length - 1).relative(right, width - 1 - left);
            int low = Math.min(base(0), base(length - 1));
            int high = Math.max(base(0), base(length - 1)) + height - 1;
            return new BoundingBox(Math.min(a.getX(), b.getX()), low, Math.min(a.getZ(), b.getZ()),
                    Math.max(a.getX(), b.getX()), high, Math.max(a.getZ(), b.getZ()));
        }
    }

    /** Every block of any of the parts. */
    record Union(List<Shape> parts) implements Shape {
        public Union {
            if (parts.isEmpty()) {
                throw new IllegalArgumentException("An empty union has no bounds");
            }
            parts = List.copyOf(parts);
        }

        @Override
        public boolean contains(int x, int y, int z) {
            for (Shape part : parts) {
                if (part.contains(x, y, z)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public BoundingBox bounds() {
            BoundingBox box = parts.get(0).bounds();
            for (int i = 1; i < parts.size(); i++) {
                box = encapsulating(box, parts.get(i).bounds());
            }
            return box;
        }

        private static BoundingBox encapsulating(BoundingBox a, BoundingBox b) {
            return new BoundingBox(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
                    Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
        }
    }
}
