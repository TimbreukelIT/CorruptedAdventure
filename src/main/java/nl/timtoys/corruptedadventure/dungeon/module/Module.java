package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;

/**
 * A builder of one kind of room or passage: a pure function from its own settings to roles, never to blocks. Immutable
 * (a record) and shared by worldgen threads.
 */
public interface Module {
    /** Every voxel it emits lies in here, in the plan's local coordinates. */
    BoundingBox bounds();

    /**
     * Puts its roles into the sink, in the plan's local coordinates. The sink only keeps what lies in
     * {@link ModuleContext#area()}: skip work outside it. A pure function of the module and the position.
     */
    void emit(RoleBuffer.Sink sink, ModuleContext ctx);
}
