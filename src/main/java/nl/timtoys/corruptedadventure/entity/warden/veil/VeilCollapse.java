package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * What the courtyard loses in phase 3, with real blocks inside the temple's restore boxes (the arena puts them back):
 * first the strip over the old river bed cracks and smokes for two seconds, five pillars break off, then the strip falls
 * from the middle out to both ends.
 */
final class VeilCollapse {
    /** Ticks of warning before anything falls; the pillars break halfway through. */
    static final int WARNING = 40;
    private static final int PILLARS_BREAK = 20;
    /** Ticks the fall takes from the plinth to the ends. */
    static final int FALL = 18;
    private static final int OFF = -1;

    private int ticks = OFF;

    void start() {
        ticks = 0;
    }

    boolean started() {
        return ticks != OFF;
    }

    void reset() {
        ticks = OFF;
    }

    void tick(ServerLevel level, WardenSite site) {
        if (ticks == OFF || ticks > WARNING + FALL) {
            return;
        }
        if (ticks < WARNING && ticks % 4 == 0) {
            warn(level, site);
        }
        if (ticks == PILLARS_BREAK) {
            breakPillars(level, site);
        }
        if (ticks >= WARNING) {
            int reach = (ticks - WARNING) * COLLAPSE_HALF_Z / FALL;
            fall(level, site, reach);
        }
        ticks++;
    }

    private void warn(ServerLevel level, WardenSite site) {
        for (int x = -COLLAPSE_HALF_X; x <= COLLAPSE_HALF_X; x++) {
            for (int z = -COLLAPSE_HALF_Z; z <= COLLAPSE_HALF_Z; z++) {
                if (!inCollapseStrip(x, z)) {
                    continue;
                }
                BlockPos pos = site.world(x, -1, z);
                // Air stays air: after a reload the warning runs again over a strip that may have fallen already.
                if (ticks == 0 && ((x * 31 + z * 17) & 3) == 0 && !level.getBlockState(pos).isAir()) {
                    level.setBlock(pos, Blocks.CRACKED_STONE_BRICKS.defaultBlockState(), Block.UPDATE_CLIENTS);
                }
                if (level.random.nextInt(6) == 0) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                            pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.3, 0.05, 0.3, 0.05);
                }
            }
        }
        if (ticks % 12 == 0) {
            level.playSound(null, site.origin(), SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        }
    }

    private void breakPillars(ServerLevel level, WardenSite site) {
        for (int[] pillar : BREAKING_PILLARS) {
            for (int y = 1; y <= PILLAR_TOP; y++) {
                remove(level, site.world(pillar[0], y, pillar[1]));
            }
            level.playSound(null, site.world(pillar[0], 1, pillar[1]), SoundEvents.GENERIC_EXPLODE.value(),
                    SoundSource.HOSTILE, 0.7F, 0.6F);
        }
    }

    private void fall(ServerLevel level, WardenSite site, int reach) {
        for (int x = -COLLAPSE_HALF_X; x <= COLLAPSE_HALF_X; x++) {
            for (int z = -reach; z <= reach; z++) {
                // The ends of the strip lie on the steps: there only the floor goes.
                if (inCollapseStrip(x, z)) {
                    remove(level, site.world(x, -1, z));
                }
            }
        }
    }

    private static void remove(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) {
            return;
        }
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state),
                pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 8, 0.3, 0.3, 0.3, 0.05);
        if (level.random.nextInt(8) == 0) {
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() - 2.0, pos.getZ() + 0.5, 3, 0.4, 0.3, 0.4, 0.02);
        }
    }
}
