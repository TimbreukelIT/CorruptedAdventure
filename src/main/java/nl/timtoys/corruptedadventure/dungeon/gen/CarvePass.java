package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/** Every element's shape becomes air at its priority: the rock it takes out, before anything is built in it. */
final class CarvePass implements Pass {
    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        BoundingBox area = b.area();
        for (Element element : ctx.elements()) {
            BoundingBox box = element.shape().bounds();
            if (!box.intersects(area)) {
                continue;
            }
            int x0 = Math.max(box.minX(), area.minX());
            int x1 = Math.min(box.maxX(), area.maxX());
            int y0 = Math.max(box.minY(), area.minY());
            int y1 = Math.min(box.maxY(), area.maxY());
            int z0 = Math.max(box.minZ(), area.minZ());
            int z1 = Math.min(box.maxZ(), area.maxZ());
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    for (int x = x0; x <= x1; x++) {
                        if (element.shape().contains(x, y, z)) {
                            b.put(x, y, z, Voxel.AIR, element.priority());
                        }
                    }
                }
            }
        }
    }
}
