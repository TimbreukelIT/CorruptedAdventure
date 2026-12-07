package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * Where a temple stands: the world position of local (0, 0, 0) and the way local +Z faces. Local block positions are
 * blocks; local {@link Vec3}s are measured from the middle of block 0 sideways and from its bottom up.
 */
public record WardenSite(BlockPos origin, Direction facing) {
    public Rotation rotation() {
        return switch (facing) {
            case WEST -> Rotation.CLOCKWISE_90;
            case NORTH -> Rotation.CLOCKWISE_180;
            case EAST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    private Rotation inverse() {
        return switch (rotation()) {
            case CLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
            case COUNTERCLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            case CLOCKWISE_180 -> Rotation.CLOCKWISE_180;
            case NONE -> Rotation.NONE;
        };
    }

    public BlockPos world(BlockPos local) {
        return origin.offset(local.rotate(rotation()));
    }

    public BlockPos world(int x, int y, int z) {
        return world(new BlockPos(x, y, z));
    }

    public BlockPos local(BlockPos world) {
        return world.subtract(origin).rotate(inverse());
    }

    public Vec3 world(Vec3 local) {
        return rotate(local, rotation()).add(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
    }

    public Vec3 local(Vec3 world) {
        return rotate(world.subtract(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5), inverse());
    }

    public BoundingBox world(BoundingBox local) {
        return BoundingBox.fromCorners(world(local.minX(), local.minY(), local.minZ()),
                world(local.maxX(), local.maxY(), local.maxZ()));
    }

    public BoundingBox local(BoundingBox world) {
        return BoundingBox.fromCorners(local(new BlockPos(world.minX(), world.minY(), world.minZ())),
                local(new BlockPos(world.maxX(), world.maxY(), world.maxZ())));
    }

    private static Vec3 rotate(Vec3 v, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x);
            case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z);
            case COUNTERCLOCKWISE_90 -> new Vec3(v.z, v.y, -v.x);
            case NONE -> v;
        };
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("origin", origin.asLong());
        tag.putInt("facing", facing.get2DDataValue());
        return tag;
    }

    public static WardenSite load(CompoundTag tag) {
        return new WardenSite(BlockPos.of(tag.getLong("origin")), Direction.from2DDataValue(tag.getInt("facing")));
    }
}
