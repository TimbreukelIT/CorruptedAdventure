package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ModuleBoundsTest {
    private static final BoundingBox EVERYWHERE = new BoundingBox(-4000, -400, -4000, 4000, 400, 4000);

    @Test
    void everyModuleOfTheSampleStaysInsideItsBounds() {
        DungeonPlan plan = SamplePlans.sample();
        for (Element element : plan.elements()) {
            check(plan, element.id(), element.module());
            assertTrue(contains(element.extent(), element.shape().bounds()), element.id() + ": shape inside extent");
        }
    }

    @Test
    void everyModuleStaysInsideItsBoundsInEveryDirection() {
        DungeonPlan plan = SamplePlans.sample();
        BlockPos at = new BlockPos(5, -3, 7);
        for (Direction forward : Direction.Plane.HORIZONTAL) {
            Transform t = Transform.at(at, forward);
            List<Module> modules = List.of(
                    new Hall(t, 13, 17, 8, 5), new Hall(t, 7, 7, 5, 8),
                    new Vault(t, 15, 19, 3, 6), new Vault(t, 9, 9, 2, 4),
                    new Corridor(t, 12, 3, 3, 6, true), new Corridor(t, 5, 5, 4, 4, false),
                    new Stair(t, 9, 3, -8, 3), new Stair(t, 12, 5, 6, 4),
                    new SpiralStair(t, 5, 12, 12, 0, 4, SpiralStair.Tread.STAIR, SpiralStair.Core.NEWEL, 0, 1),
                    new SpiralStair(t, 7, 20, 16, 5, 5, SpiralStair.Tread.SLAB, SpiralStair.Core.WELL, 6, 3),
                    new SwitchbackStair(t, 3, 8, 10, 3), new Shaft(t, 5, 7, 12),
                    new GateOpening(t, 3, 4, 3, true), new GateOpening(t, 5, 5, 4, false));
            for (Module module : modules) {
                check(plan, forward + " " + module, module);
            }
        }
    }

    private static void check(DungeonPlan plan, String what, Module module) {
        BoundingBox bounds = module.bounds();
        List<BlockPos> outside = new ArrayList<>();
        module.emit(new RoleBuffer.Sink() {
            @Override
            public void put(int x, int y, int z, Voxel v, int priority) {
                if (!bounds.isInside(x, y, z)) {
                    outside.add(new BlockPos(x, y, z));
                }
            }

            @Override
            public Voxel get(int x, int y, int z) {
                return Voxel.KEEP;
            }
        }, new ModuleContext(plan, EVERYWHERE, 10));
        assertTrue(outside.isEmpty(), what + " puts outside " + bounds + ": " + outside.stream().limit(5).toList());
    }

    private static boolean contains(BoundingBox outer, BoundingBox inner) {
        return outer.minX() <= inner.minX() && outer.minY() <= inner.minY() && outer.minZ() <= inner.minZ()
                && outer.maxX() >= inner.maxX() && outer.maxY() >= inner.maxY() && outer.maxZ() >= inner.maxZ();
    }
}
