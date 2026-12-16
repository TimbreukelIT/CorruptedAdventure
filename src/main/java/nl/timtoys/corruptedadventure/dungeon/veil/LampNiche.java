package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * A veil lamp's niche cut into a wall another element built, as {@link PillaredVault} cuts its own: two free blocks and
 * a small arch over them. The lamp itself is a fixed block of the blueprint. Plan coordinates.
 *
 * @param foot the niche's lower free block, where the lamp stands, in the wall's inner layer
 */
public record LampNiche(BlockPos foot) implements Module {
    @Override
    public BoundingBox bounds() {
        return new BoundingBox(foot.getX(), foot.getY(), foot.getZ(), foot.getX(), foot.getY() + 2, foot.getZ());
    }

    public Shape shape() {
        return new Shape.Box(new BoundingBox(foot.getX(), foot.getY(), foot.getZ(), foot.getX(), foot.getY() + 1, foot.getZ()));
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
        if (s.clip(bounds()) == null) {
            return;
        }
        s.fill(foot.getX(), foot.getY(), foot.getZ(), foot.getX(), foot.getY() + 1, foot.getZ(), Voxel.AIR, 0);
        s.put(foot.getX(), foot.getY() + 2, foot.getZ(), Voxel.of(Role.ARCH), 0);
    }
}
