package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;

/** The bell in the cloister's tower: one low stroke from the belfry, heard through the whole dungeon below. */
public final class VeilBell {
    static final String MARK = "bell";

    private VeilBell() {
    }

    public static void strike(ServerLevel level, DungeonPlan plan) {
        BlockPos pos = plan.site().world(plan.marks().getOrDefault(MARK, VeilDungeonLayout.BELL));
        level.playSound(null, pos, SoundEvents.BELL_BLOCK, SoundSource.BLOCKS, 6.0F, 0.5F);
        level.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 3.0F, 0.6F);
    }
}
