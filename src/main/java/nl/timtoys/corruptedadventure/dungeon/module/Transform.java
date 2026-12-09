package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Where a module's own frame lies in the plan: mirrored first (x to -x), then turned, then moved. A module builds along
 * its own +Z and lets the transform place it.
 */
public record Transform(BlockPos offset, Rotation rotation, boolean mirror) {
    public static final Transform IDENTITY = new Transform(BlockPos.ZERO, Rotation.NONE, false);

    public static Transform at(BlockPos offset, Direction forward) {
        return new Transform(offset, rotationOf(forward), false);
    }

    /** The turn that makes the frame's +Z point {@code forward}. */
    public static Rotation rotationOf(Direction forward) {
        return switch (forward) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    public BlockPos apply(int x, int y, int z) {
        return offset.offset(new BlockPos(mirror ? -x : x, y, z).rotate(rotation));
    }

    public BlockPos apply(BlockPos local) {
        return apply(local.getX(), local.getY(), local.getZ());
    }

    public Direction apply(Direction direction) {
        Direction mirrored = mirror && direction.getAxis() == Direction.Axis.X ? direction.getOpposite() : direction;
        return rotation.rotate(mirrored);
    }

    public BoundingBox apply(BoundingBox local) {
        return BoundingBox.fromCorners(apply(local.minX(), local.minY(), local.minZ()),
                apply(local.maxX(), local.maxY(), local.maxZ()));
    }

    /** From the plan back into this frame. */
    public BlockPos invert(BlockPos plan) {
        BlockPos turned = plan.subtract(offset).rotate(inverse(rotation));
        return mirror ? new BlockPos(-turned.getX(), turned.getY(), turned.getZ()) : turned;
    }

    public BoundingBox invert(BoundingBox plan) {
        return BoundingBox.fromCorners(invert(new BlockPos(plan.minX(), plan.minY(), plan.minZ())),
                invert(new BlockPos(plan.maxX(), plan.maxY(), plan.maxZ())));
    }

    /** {@code inner} placed in this frame: {@code then(inner).apply(p) == apply(inner.apply(p))}. */
    public Transform then(Transform inner) {
        Rotation turn = rotation.getRotated(mirror ? inverse(inner.rotation) : inner.rotation);
        return new Transform(apply(inner.offset), turn, mirror ^ inner.mirror);
    }

    static Rotation inverse(Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            default -> rotation;
        };
    }
}
