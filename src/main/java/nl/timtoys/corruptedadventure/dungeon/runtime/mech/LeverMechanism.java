package nl.timtoys.corruptedadventure.dungeon.runtime.mech;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanism;

/**
 * {@code lever}: a vanilla lever at the box's corner. Pulling it sets {@code lever.<id>} (permanent for a shortcut) for
 * everyone; it cannot be pulled back, the flag decides how it stands.
 */
final class LeverMechanism implements Mechanism {
    static final String TYPE = "lever";

    @Override
    public void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant) {
        BlockPos pos = plan.site().world(spec.box().minX(), spec.box().minY(), spec.box().minZ());
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof LeverBlock && state.getValue(BlockStateProperties.POWERED) != open) {
            level.setBlock(pos, state.setValue(BlockStateProperties.POWERED, open), Block.UPDATE_ALL);
            if (!instant) {
                level.playSound(null, pos, SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.6F, open ? 0.6F : 0.5F);
            }
        }
    }

    /** The lever's own use is replaced by the flag. */
    static void onUse(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(level.getBlockState(event.getPos()).getBlock() instanceof LeverBlock)) {
            return;
        }
        Dungeons dungeons = Dungeons.existing(level);
        DungeonInstance dungeon = dungeons == null ? null : dungeons.at(event.getPos());
        if (dungeon == null) {
            return;
        }
        dungeon.mechanismAt(TYPE, event.getPos()).ifPresent(spec -> {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
            // RightClickBlock comes before vanilla's spectator check: a spectator pulls nothing, like every trigger.
            if (event.getEntity().isSpectator()) {
                return;
            }
            String flag = TYPE + "." + spec.id();
            if (!dungeon.flag(flag)) {
                dungeon.setFlag(flag, true, spec.permanent());
            }
        });
    }
}
