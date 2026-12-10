package nl.timtoys.corruptedadventure.dungeon.gen;

import nl.timtoys.corruptedadventure.dungeon.module.SurfaceModule;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.temple.blend.TempleBlend;

/**
 * Melts the parts at the surface into the land with the temples' blend (slopes, rubble, growth round the footprint).
 * Runs before the writer, so what the dungeon builds always wins over the blend.
 */
final class BlendPass implements Pass {
    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        if (ctx.canvas() == null || ctx.style() == null) {
            return;
        }
        for (Element element : ctx.elements()) {
            if (element.surface() && element.module() instanceof SurfaceModule surface) {
                new TempleBlend(ctx.canvas(), surface.blendFootprint(), surface.blendEdge(), ctx.style().blend()).apply();
            }
        }
    }
}
