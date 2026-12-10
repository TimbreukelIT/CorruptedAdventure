package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanism;

/**
 * {@code veil_lamp}: the veil lamps in a box. Open, they burn for good (the Lanternbearer has fallen: the crypt stays
 * lit); closed, a lamp fixed that way goes out again (a reset). Lamps a player lit himself keep their own time. The flag
 * the lamps set when enough burn at once ({@code args.sets}, {@code args.needed}) is the Veil system's work.
 */
final class VeilLampMechanism implements Mechanism {
    static final String TYPE = "veil_lamp";

    @Override
    public void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant) {
        BoundingBox box = plan.site().world(spec.box());
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof VeilLampBlock)) {
                continue;
            }
            VeilLampBlock.Phase phase = state.getValue(VeilLampBlock.PHASE);
            if (open && phase != VeilLampBlock.Phase.FIXED) {
                level.setBlock(pos, state.setValue(VeilLampBlock.PHASE, VeilLampBlock.Phase.FIXED), Block.UPDATE_ALL);
            } else if (!open && phase == VeilLampBlock.Phase.FIXED) {
                level.setBlock(pos, state.setValue(VeilLampBlock.PHASE, VeilLampBlock.Phase.OFF), Block.UPDATE_ALL);
            }
        }
    }
}
