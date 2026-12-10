package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** D3: a shape turned into world coordinates holds exactly the turned blocks, for every facing of the site. */
class WorldShapesTest {
    @Test
    void everyShapeHoldsTheSameBlocksInTheWorld() {
        List<Shape> shapes = new ArrayList<>(SamplePlans.ELEMENTS.stream().map(e -> e.shape()).toList());
        shapes.add(new Shape.Cylinder(3, -4, 5.0, -10, -2));
        for (Direction along : Direction.Plane.HORIZONTAL) {
            shapes.add(new Shape.Prism(new BlockPos(2, -5, 1), along, 9, 4, 3, -5));
            shapes.add(new Shape.Prism(new BlockPos(-1, 0, 3), along, 7, 5, 2, 7));
        }
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            WardenSite site = new WardenSite(new BlockPos(-317, 41, 1205), facing);
            for (Shape shape : shapes) {
                Shape world = WorldShapes.world(shape, site);
                assertEquals(site.world(shape.bounds()), world.bounds(), facing + " " + shape);
                BoundingBox b = shape.bounds().inflatedBy(2);
                for (int x = b.minX(); x <= b.maxX(); x++) {
                    for (int y = b.minY(); y <= b.maxY(); y++) {
                        for (int z = b.minZ(); z <= b.maxZ(); z++) {
                            BlockPos at = site.world(x, y, z);
                            assertEquals(shape.contains(x, y, z), world.contains(at.getX(), at.getY(), at.getZ()),
                                    facing + " " + shape + " at " + x + " " + y + " " + z);
                        }
                    }
                }
            }
        }
    }
}
