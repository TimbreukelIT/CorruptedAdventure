package nl.timtoys.corruptedadventure.dungeon.gen;

import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * What the passes of one chunk share: the plan and the elements that reach the chunk (in plan order); the canvas and
 * style only for the passes that write blocks.
 */
record PassContext(DungeonPlan plan, List<Element> elements, @Nullable TempleCanvas canvas, @Nullable DungeonStyle style) {
}
