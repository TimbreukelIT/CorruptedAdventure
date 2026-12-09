package nl.timtoys.corruptedadventure.dungeon.plan;

import nl.timtoys.corruptedadventure.dungeon.module.Module;

/**
 * One built part of a plan: the rock its {@code shape} takes out and what its {@code module} builds there.
 *
 * @param node     the graph node it belongs to (an edge's element names the node it leads from)
 * @param priority where elements overlap, the higher one wins voxel by voxel (a doorway beats a wall)
 * @param surface  it meets the natural surface: blended into the land, and no guard against features
 */
public record Element(String id, String node, Shape shape, Module module, int priority, boolean surface) {
}
