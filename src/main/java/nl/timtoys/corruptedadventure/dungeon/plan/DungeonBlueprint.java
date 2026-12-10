package nl.timtoys.corruptedadventure.dungeon.plan;

import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;

/**
 * The design of one boundary's dungeon: a hand made mission graph and the embedding that turns it into rooms and
 * passages fitted to the terrain. One shared instance per kind, used by worldgen threads, so it holds no state.
 */
public interface DungeonBlueprint {
    /** Raise on every change that moves or reshapes anything: a generated world never mixes two versions. */
    int version();

    MissionGraph graph();

    /** The plan of this dungeon at a site. Pure: the same site, terrain and seed always give an equal plan. */
    DungeonPlan embed(DungeonSite site, TerrainProbe terrain, long seed);

    /** How it looks: its palettes, wear, rock and blend. Called on worldgen threads; build it once. */
    default DungeonStyle style() {
        return DungeonStyle.standard();
    }

    /**
     * The fixed blocks no role stands for (a hearth, a lever, lamps, a loot chest, props), placed after the roles of the
     * same chunk; the canvas keeps only what lies in that chunk. Default none.
     */
    default void furnish(DungeonPlan plan, TempleCanvas canvas) {
    }
}
