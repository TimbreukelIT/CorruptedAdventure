package nl.timtoys.corruptedadventure.dungeon.module;

import nl.timtoys.corruptedadventure.temple.blend.Footprint;
import nl.timtoys.corruptedadventure.temple.blend.TempleBlend;

/** A module that meets the natural surface: the land round the part above ground is blended into it. */
public interface SurfaceModule extends Module {
    /** The part above ground, in the plan's local coordinates. */
    Footprint blendFootprint();

    /** The height the land rises or falls to at the footprint's edge, as the first free local y. */
    TempleBlend.Edge blendEdge();
}
