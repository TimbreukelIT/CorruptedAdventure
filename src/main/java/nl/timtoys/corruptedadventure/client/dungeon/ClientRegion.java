package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import org.jetbrains.annotations.Nullable;

/** A region of a dungeon as the server sent it, in world blocks (the box is inclusive), with its profile looked up. */
record ClientRegion(WardenKind kind, String id, BoundingBox box, FogProfile profile, float density,
                    @Nullable ResourceLocation ambient) {

    boolean contains(Vec3 at) {
        return at.x >= box.minX() && at.x < box.maxX() + 1 && at.y >= box.minY() && at.y < box.maxY() + 1
                && at.z >= box.minZ() && at.z < box.maxZ() + 1;
    }

    long volume() {
        return (long) box.getXSpan() * box.getYSpan() * box.getZSpan();
    }

    /** The loop to play inside: its own, else its profile's, else none. */
    @Nullable
    ResourceLocation loop() {
        return ambient != null ? ambient : profile.ambient();
    }

    double centreX() {
        return (box.minX() + box.maxX() + 1) * 0.5;
    }

    double centreZ() {
        return (box.minZ() + box.maxZ() + 1) * 0.5;
    }

    /** Distance squared from {@code at} to the box (0 inside it). */
    double distanceSqr(Vec3 at) {
        double dy = Math.max(0.0, Math.max(box.minY() - at.y, at.y - (box.maxY() + 1)));
        return flatDistanceSqr(at) + dy * dy;
    }

    /** Horizontal distance squared from {@code at} to the box (0 inside it). */
    double flatDistanceSqr(Vec3 at) {
        double dx = Math.max(0.0, Math.max(box.minX() - at.x, at.x - (box.maxX() + 1)));
        double dz = Math.max(0.0, Math.max(box.minZ() - at.z, at.z - (box.maxZ() + 1)));
        return dx * dx + dz * dz;
    }
}
