package nl.timtoys.corruptedadventure.dungeon.gen;

import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;

/** Every element's module builds its roles into the carved rock, in plan order. */
final class StructurePass implements Pass {
    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        for (Element element : ctx.elements()) {
            if (element.module().bounds().intersects(b.area())) {
                element.module().emit(b.sink(), new ModuleContext(ctx.plan(), b.area(), element.priority()));
            }
        }
    }
}
