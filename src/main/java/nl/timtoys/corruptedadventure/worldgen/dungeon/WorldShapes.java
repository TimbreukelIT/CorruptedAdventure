package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.ArrayList;
import java.util.List;

/**
 * A plan's shapes in world coordinates. The site's turn is a quarter turn of whole blocks round a block middle, so every
 * kind of shape stays the same kind: {@code world(s).contains(site.world(p)) == s.contains(p)} for every block p.
 */
public final class WorldShapes {
    private WorldShapes() {
    }

    public static Shape world(Shape local, WardenSite site) {
        return switch (local) {
            case Shape.Box box -> new Shape.Box(site.world(box.box()));
            case Shape.Cylinder c -> {
                BlockPos centre = site.world(c.centreX(), c.minY(), c.centreZ());
                yield new Shape.Cylinder(centre.getX(), centre.getZ(), c.radius(), centre.getY(),
                        centre.getY() + c.maxY() - c.minY());
            }
            case Shape.Prism p -> new Shape.Prism(site.world(p.start()), site.rotation().rotate(p.along()), p.length(),
                    p.width(), p.height(), p.rise());
            case Shape.Union u -> {
                List<Shape> parts = new ArrayList<>(u.parts().size());
                for (Shape part : u.parts()) {
                    parts.add(world(part, site));
                }
                yield new Shape.Union(parts);
            }
        };
    }
}
