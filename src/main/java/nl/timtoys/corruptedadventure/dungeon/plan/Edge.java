package nl.timtoys.corruptedadventure.dungeon.plan;

import org.jetbrains.annotations.Nullable;

/**
 * A way between two nodes.
 *
 * @param lock   the flag that must be on before it can be passed, or null for an open way
 * @param oneWay passable only from {@code from} to {@code to} until opened (a shortcut, a drop)
 */
public record Edge(String from, String to, EdgeKind kind, @Nullable String lock, boolean oneWay) {
}
