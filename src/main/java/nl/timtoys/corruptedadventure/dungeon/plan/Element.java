package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.module.Module;

/**
 * One built part of a plan: the rock its {@code shape} takes out and what its {@code module} builds there.
 *
 * @param node     the graph node it belongs to (an edge's element names the node it leads from)
 * @param priority where elements overlap, the higher one wins voxel by voxel (a doorway beats a wall)
 * @param surface  it meets the natural surface: blended into the land, and no guard against features
 */
public record Element(String id, String node, Shape shape, Module module, int priority, boolean surface) {
    /** Everything it touches: its shape and what its module builds. */
    public BoundingBox extent() {
        BoundingBox a = shape.bounds();
        BoundingBox b = module.bounds();
        return new BoundingBox(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
                Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
    }
}
