package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape;
import org.joml.Vector3f;

/**
 * What the arena does in the Sun Warden's fight, with real blocks (the warden's arena restores them): four pillars
 * collapse, dunes slide over the floor, a seal pedestal's dew wave sweeps them away, and in phase 3 the storm wall
 * closes in. Server only.
 */
final class SunArenaChanges {
    private static final int DUNE_PERIOD = 5;
    private static final int COLLAPSE_WARNING = 50;
    private static final int FLOOR = (int) SunTempleShape.FLOOR_RADIUS;
    /** Blocks around its feet that the dunes leave alone. */
    private static final double FOOTPRINT = 2.5;
    private static final DustParticleOptions DEW = new DustParticleOptions(new Vector3f(0.55F, 0.85F, 0.95F), 2.5F);

    private final SunWarden warden;
    private int duneTicks;
    private double shift;
    private int calm;
    private int collapse = -1;
    private int stormTicks;
    /** Bit i: pedestal i has spent its dew wave. */
    private int spent;
    private int waveTicks = -1;
    private Vec3 waveFrom = Vec3.ZERO;
    /** The phase the arena is in: it follows the warden's on the break frame of the phase clip. */
    private int arenaPhase = 1;

    SunArenaChanges(SunWarden warden) {
        this.warden = warden;
    }

    void reset() {
        duneTicks = 0;
        shift = 0.0;
        calm = 0;
        collapse = -1;
        stormTicks = 0;
        spent = 0;
        waveTicks = -1;
        arenaPhase = 1;
    }

    /** The break frame of phase {@code phase}'s clip: the pillars start to fall, or the dunes go and the storm comes. */
    void startPhase(ServerLevel level, int phase) {
        arenaPhase = phase;
        if (phase == 2) {
            collapse = 0;
        } else if (phase == 3) {
            clearDunes(level, Double.MAX_VALUE, warden.arenaCenter());
            stormTicks = 0;
        }
    }

    /** The spent dew waves (bit i: pedestal i), for the warden's save data: a reload gives none of them back. */
    int spent() {
        return spent;
    }

    void restoreSpent(int bits) {
        spent = bits & 0b1111;
    }

    void tick(ServerLevel level) {
        if (arenaPhase < warden.phase() && !warden.isChangingPhase()) {
            catchUp(level, warden.phase());
        }
        if (collapse >= 0) {
            tickCollapse(level);
        }
        if (calm > 0) {
            calm--;
        }
        if (waveTicks >= 0) {
            tickWave(level);
        }
        if (arenaPhase == 2) {
            tickDunes(level);
        } else if (arenaPhase >= 3) {
            tickStorm(level);
        }
    }

    /**
     * After a load the break frame went by unseen (the phase change is not saved): what it would have done, once. The
     * pillars fall if they still stand (also after a load in the middle of their fall), and phase 3 has no dunes.
     */
    private void catchUp(ServerLevel level, int phase) {
        if (phase >= 2 && collapse < 0 && pillarsStand(level)) {
            collapse = 0;
        }
        if (phase >= 3) {
            clearDunes(level, Double.MAX_VALUE, warden.arenaCenter());
        }
        arenaPhase = phase;
    }

    /** Whether one of the pillars that fall in phase 2 still has its lowest course above the stump. */
    private boolean pillarsStand(ServerLevel level) {
        for (int index : SunTempleShape.fallingPillars()) {
            int[] centre = SunTempleShape.pillars()[index];
            if (!level.getBlockState(warden.arenaBlock(centre[0], 1, centre[1])).isAir()) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ dunes

    private void tickDunes(ServerLevel level) {
        if (calm > 0) {
            return;
        }
        Block dune = SunWardenContent.DUNE_SAND.get();
        if (++duneTicks % DUNE_PERIOD == 0) {
            shift += SunWardenConfig.DUNE_SPEED.get() * DUNE_PERIOD / 20.0;
            for (int x = -FLOOR; x <= FLOOR; x++) {
                for (int z = -FLOOR; z <= FLOOR; z++) {
                    layDune(level, x, z, dune);
                }
            }
        }
        for (ServerPlayer player : warden.fighters()) {
            BlockState at = level.getBlockState(player.blockPosition());
            // Deep in a crest the sand holds you.
            if (at.is(dune) && at.getValue(SnowLayerBlock.LAYERS) >= 3) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 1, false, false, true));
            }
        }
    }

    private void layDune(ServerLevel level, int x, int z, Block dune) {
        if (!SunTempleShape.isFloor(x, z) || SunTempleShape.isPillar(x, z) || nearSocket(x, z)) {
            return;
        }
        BlockPos pos = warden.arenaBlock(x, 0, z);
        // Its footprint stays as it is: no sand that lifts it by an eighth of a block every few ticks.
        double dx = pos.getX() + 0.5 - warden.getX();
        double dz = pos.getZ() + 0.5 - warden.getZ();
        if (dx * dx + dz * dz <= FOOTPRINT * FOOTPRINT) {
            return;
        }
        BlockState current = level.getBlockState(pos);
        if (!current.isAir() && !current.is(dune)) {
            return;
        }
        int layers = SunDunes.layers(x, z, shift);
        BlockState wanted = layers == 0 ? Blocks.AIR.defaultBlockState()
                : dune.defaultBlockState().setValue(SnowLayerBlock.LAYERS, layers);
        if (current != wanted) {
            level.setBlock(pos, wanted, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    private static boolean nearSocket(int x, int z) {
        for (int[] socket : SunTempleShape.sockets()) {
            if (Math.abs(x - socket[0]) <= 1 && Math.abs(z - socket[1]) <= 1) {
                return true;
            }
        }
        return false;
    }

    private void clearDunes(ServerLevel level, double radius, Vec3 from) {
        Block dune = SunWardenContent.DUNE_SAND.get();
        for (int x = -FLOOR; x <= FLOOR; x++) {
            for (int z = -FLOOR; z <= FLOOR; z++) {
                BlockPos pos = warden.arenaBlock(x, 0, z);
                double dx = pos.getX() + 0.5 - from.x;
                double dz = pos.getZ() + 0.5 - from.z;
                if (dx * dx + dz * dz <= radius * radius && level.getBlockState(pos).is(dune)) {
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ dew wave

    /**
     * Whether pedestal {@code index} still had its wave; once per pedestal per fight. Not during a phase change: its
     * stagger would cut off the phase clip, the stun would fall in the change it cannot be hurt in, and the arena has
     * not changed yet. The pedestal keeps its wave for after.
     */
    boolean useDew(ServerLevel level, BlockPos pedestal, int index) {
        if (warden.phase() < 2 || warden.isChangingPhase() || (spent & 1 << index) != 0) {
            return false;
        }
        spent |= 1 << index;
        calm = SunWardenConfig.DEW_CALM_TICKS.get();
        waveTicks = 0;
        waveFrom = Vec3.atBottomCenterOf(pedestal).add(0.0, 1.0, 0.0);
        level.playSound(null, pedestal, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 3.0F, 0.6F);
        level.playSound(null, pedestal, SoundEvents.GENERIC_SPLASH, SoundSource.BLOCKS, 2.0F, 0.7F);
        warden.stun(SunWardenConfig.DEW_STUN_TICKS.get());
        return true;
    }

    private void tickWave(ServerLevel level) {
        waveTicks++;
        double radius = waveTicks * 1.6;
        clearDunes(level, radius, waveFrom);
        Vec3 center = warden.arenaCenter();
        int points = (int) (radius * 3) + 8;
        for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2 / points;
            double x = waveFrom.x + Math.cos(angle) * radius;
            double z = waveFrom.z + Math.sin(angle) * radius;
            if (center.distanceToSqr(x, center.y, z) < SunTempleShape.ARENA_RADIUS * SunTempleShape.ARENA_RADIUS) {
                level.sendParticles(DEW, x, waveFrom.y, z, 1, 0.1, 0.4, 0.1, 0.0);
            }
        }
        if (radius > SunTempleShape.ARENA_RADIUS * 2) {
            waveTicks = -1;
        }
    }

    // ------------------------------------------------------------------------------------------------ pillars

    private void tickCollapse(ServerLevel level) {
        int t = collapse++;
        int longest = 0;
        for (int index : SunTempleShape.fallingPillars()) {
            int[] centre = SunTempleShape.pillars()[index];
            int height = SunTempleShape.pillarHeight(index);
            longest = Math.max(longest, height);
            Vec3 middle = Vec3.atBottomCenterOf(warden.arenaBlock(centre[0], 0, centre[1]));
            if (t < COLLAPSE_WARNING) {
                warnCollapse(level, middle, height, t);
            } else {
                // One course per tick from the lamp down; the foot stays as a broken stump.
                int y = height - (t - COLLAPSE_WARNING);
                if (y >= 1) {
                    breakCourse(level, centre, y);
                }
                if (y == 1) {
                    level.playSound(null, BlockPos.containing(middle), SoundEvents.GENERIC_EXPLODE.value(),
                            SoundSource.BLOCKS, 1.5F, 0.6F);
                    crush(middle);
                }
            }
        }
        if (t >= COLLAPSE_WARNING + longest) {
            collapse = -1;
        }
    }

    private static void warnCollapse(ServerLevel level, Vec3 middle, int height, int t) {
        if (t % 5 == 0) {
            BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
            level.sendParticles(dust, middle.x, middle.y + height, middle.z, 12, 1.0, 0.2, 1.0, 0.0);
        }
        if (t % 20 == 0) {
            level.playSound(null, BlockPos.containing(middle), SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
        }
    }

    private void breakCourse(ServerLevel level, int[] centre, int y) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos pos = warden.arenaBlock(centre[0] + dx, y, centre[1] + dz);
                BlockState state = level.getBlockState(pos);
                if (!state.isAir()) {
                    level.levelEvent(2001, pos, Block.getId(state));
                    level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
    }

    private void crush(Vec3 middle) {
        for (ServerPlayer player : warden.fighters()) {
            if (player.position().distanceToSqr(middle) < 3.5 * 3.5) {
                player.hurt(warden.damageSources().mobAttack(warden), SunWardenConfig.SPIKE_DAMAGE.get().floatValue());
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ storm

    private void tickStorm(ServerLevel level) {
        double start = SunWardenConfig.STORM_START.get() * SunTempleShape.FLOOR_RADIUS;
        double end = Math.min(start, SunWardenConfig.STORM_END.get() * SunTempleShape.FLOOR_RADIUS);
        double t = Math.min(1.0, stormTicks / (SunWardenConfig.STORM_CLOSE_SECONDS.get() * 20.0));
        double radius = start + (end - start) * t;
        warden.setStormRadius((float) radius);
        if (++stormTicks % 20 != 0) {
            return;
        }
        Vec3 center = warden.arenaCenter();
        for (ServerPlayer player : warden.fighters()) {
            double dx = player.getX() - center.x;
            double dz = player.getZ() - center.z;
            if (dx * dx + dz * dz > radius * radius) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false, true));
                player.hurt(warden.damageSources().mobAttack(warden), SunWardenConfig.STORM_DAMAGE.get().floatValue());
            }
        }
    }
}
