package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.AshswornConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.registry.ModAshsworn;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan;
import nl.timtoys.corruptedadventure.temple.ashsworn.AshswornTemple;

import java.util.List;

/**
 * What the Temple of the Broken Spring does during the fight: the scorching ash cloud with clean air round the
 * pedestals, the lava channels with their bridges of cold lava, and the flood through the broken water gate with its
 * wet floor and bursts of steam. Real blocks inside the temple's restore boxes: the shared arena puts them back.
 */
public final class AshswornArenaChanges {
    /** Block updates for the channels: no neighbour updates, the lava stays in its bed. */
    private static final int STILL = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final int STEAM_WARNING = 25;

    private AshswornArenaChanges() {
    }

    // ------------------------------------------------------------------------------------------------ phase 1

    /** Whether a position is in the clean air round one of the pedestals. */
    public static boolean inCleanAir(WardenSite site, Vec3 position, double radius) {
        Vec3 local = site.local(position);
        for (AshswornArenaPlan.Cell pedestal : AshswornArenaPlan.pedestals()) {
            double dx = local.x - pedestal.u();
            double dz = local.z + pedestal.w();
            if (dx * dx + dz * dz <= radius * radius) {
                return true;
            }
        }
        return false;
    }

    static void ashCloud(ServerLevel level, WardenSite site, List<ServerPlayer> fighters, int ticks) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        double radius = config.bubbleRadius.get();
        if (ticks % config.ashDamageTicks.get() == 0) {
            for (ServerPlayer player : fighters) {
                if (!inCleanAir(site, player.position(), radius) && !player.isCreative()
                        && player.hurt(level.damageSources().inFire(), config.ashDamage.get().floatValue())) {
                    level.sendParticles(ParticleTypes.SMALL_FLAME, player.getX(), player.getY() + 0.2, player.getZ(), 4,
                            0.3, 0.1, 0.3, 0.01);
                }
            }
        }
        // The edge of each bubble, so it can be found in the dark.
        if (ticks % 5 == 0) {
            for (AshswornArenaPlan.Cell pedestal : AshswornArenaPlan.pedestals()) {
                Vec3 middle = site.world(Vec3.atLowerCornerOf(AshswornTemple.local(pedestal.u(), 1, pedestal.w())));
                for (int i = 0; i < 6; i++) {
                    double a = level.random.nextDouble() * Math.PI * 2.0;
                    level.sendParticles(ParticleTypes.SNOWFLAKE, middle.x + Math.cos(a) * radius,
                            middle.y + level.random.nextDouble() * 2.5, middle.z + Math.sin(a) * radius, 1,
                            0.0, 0.0, 0.0, 0.0);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ phase 2

    /** Smoke and flame over the floor where it is about to break open. */
    static void warnChannels(ServerLevel level, WardenSite site) {
        forChannels((u, w, bridge) -> {
            if (level.random.nextInt(3) == 0) {
                Vec3 p = site.world(Vec3.atLowerCornerOf(AshswornTemple.local(u, 1, w)));
                level.sendParticles(bridge ? ParticleTypes.SMOKE : ParticleTypes.FLAME, p.x, p.y + 0.1, p.z, 1,
                        0.3, 0.0, 0.3, 0.0);
            }
        });
    }

    /**
     * Breaks the channels open between {@code inner} (inclusive) and {@code outer} blocks from the arena's middle; the
     * plant opens them as a wave, ring by ring. The first ring sounds.
     */
    public static void openChannels(ServerLevel level, WardenSite site, double inner, double outer) {
        forChannels((u, w, bridge) -> {
            double distance = Math.sqrt(u * u + w * w);
            if (distance >= inner && distance < outer) {
                BlockPos floor = site.world(AshswornTemple.local(u, 0, w));
                level.setBlock(floor, bridge ? ModBlocks.COLD_LAVA.get().defaultBlockState()
                        : Blocks.LAVA.defaultBlockState(), STILL);
                if (!bridge && level.random.nextInt(6) == 0) {
                    level.sendParticles(ParticleTypes.LAVA, floor.getX() + 0.5, floor.getY() + 1.0, floor.getZ() + 0.5,
                            1, 0.2, 0.1, 0.2, 0.0);
                }
            }
        });
        if (inner <= 0.0) {
            BlockPos middle = site.origin();
            level.playSound(null, middle, SoundEvents.LAVA_AMBIENT, SoundSource.HOSTILE, 4.0F, 0.6F);
            level.playSound(null, middle, SoundEvents.BASALT_BREAK, SoundSource.HOSTILE, 4.0F, 0.5F);
        }
    }

    /** How far from the arena's middle the channels run, blocks (the wave's last ring takes whatever lies beyond). */
    static double channelReach() {
        return AshswornArenaPlan.RADIUS;
    }

    private interface ChannelCell {
        void accept(int u, int w, boolean bridge);
    }

    private static void forChannels(ChannelCell action) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        int ring = config.lavaRingWidth.get();
        int cross = config.lavaCrossWidth.get();
        double reach = config.bridgeReach.get();
        int r = (int) AshswornArenaPlan.RADIUS;
        for (int u = -r; u <= r; u++) {
            for (int w = -r; w <= r; w++) {
                if (AshswornArenaPlan.isChannel(u, w, ring, cross) && !AshswornArenaPlan.isPillar(u, w)) {
                    action.accept(u, w, AshswornArenaPlan.isBridge(u, w, reach));
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ phase 3

    /** The water gate breaks, the lava stiffens, the floor turns slick and the basin pours in. */
    public static void flood(ServerLevel level, WardenSite site) {
        int r = (int) AshswornArenaPlan.RADIUS;
        BlockState wet = ModAshsworn.WET_BASALT.get().defaultBlockState();
        BlockState cold = ModBlocks.COLD_LAVA.get().defaultBlockState();
        for (int u = -r; u <= r; u++) {
            for (int w = -r; w <= r; w++) {
                if (!AshswornArenaPlan.inArena(u, w) || AshswornArenaPlan.isDais(u, w)) {
                    continue;
                }
                BlockPos floor = site.world(AshswornTemple.local(u, 0, w));
                BlockState state = level.getBlockState(floor);
                if (state.is(Blocks.LAVA) || state.is(cold.getBlock())) {
                    level.setBlock(floor, cold, STILL);
                    level.sendParticles(ParticleTypes.CLOUD, floor.getX() + 0.5, floor.getY() + 1.2, floor.getZ() + 0.5,
                            2, 0.3, 0.3, 0.3, 0.02);
                } else if (!AshswornArenaPlan.isPillar(u, w)) {
                    level.setBlock(floor, wet, STILL);
                }
            }
        }
        for (int u = -AshswornArenaPlan.WATER_GATE_HALF; u <= AshswornArenaPlan.WATER_GATE_HALF; u++) {
            for (int w = AshswornArenaPlan.GATE_NEAR; w <= AshswornArenaPlan.GATE_FAR; w++) {
                for (int y = 1; y <= AshswornArenaPlan.WATER_GATE_HEIGHT; y++) {
                    BlockPos pos = site.world(AshswornTemple.local(u, y, w));
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir() && state.getFluidState().isEmpty()) {
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5,
                                pos.getY() + 0.5, pos.getZ() + 0.5, 4, 0.3, 0.3, 0.3, 0.1);
                    }
                    // With neighbour updates: the basin's water comes after it.
                    level.setBlock(pos, y <= AshswornArenaPlan.BASIN_LEVEL ? Blocks.WATER.defaultBlockState()
                            : Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
                }
            }
        }
        BlockPos gate = site.world(AshswornTemple.local(0, 3, AshswornArenaPlan.GATE_NEAR));
        level.playSound(null, gate, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 4.0F, 0.5F);
        level.playSound(null, gate, SoundEvents.AMBIENT_UNDERWATER_ENTER, SoundSource.HOSTILE, 4.0F, 0.6F);
    }

    /**
     * A burst of steam: it hisses on the floor under a fighter first, then scalds whoever is still there.
     *
     * @param spot the burst announced earlier, or null
     * @return the burst to carry into the next tick, or null
     */
    static Vec3 steam(ServerLevel level, WardenSite site, List<ServerPlayer> fighters, Vec3 spot, int ticks) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        int phase = ticks % Math.max(config.steamIntervalTicks.get(), STEAM_WARNING + 1);
        if (phase == 0 && !fighters.isEmpty()) {
            ServerPlayer target = fighters.get(level.random.nextInt(fighters.size()));
            Vec3 floor = new Vec3(target.getX(), site.origin().getY(), target.getZ());
            level.playSound(null, floor.x, floor.y, floor.z, SoundEvents.LAVA_EXTINGUISH, SoundSource.HOSTILE, 1.5F, 1.4F);
            return floor;
        }
        if (spot == null) {
            return null;
        }
        double radius = config.steamRadius.get();
        if (phase < STEAM_WARNING) {
            level.sendParticles(ParticleTypes.BUBBLE_POP, spot.x, spot.y + 0.1, spot.z, 12, radius * 0.5, 0.0, radius * 0.5, 0.02);
            level.sendParticles(ParticleTypes.WHITE_SMOKE, spot.x, spot.y + 0.1, spot.z, 4, radius * 0.5, 0.0, radius * 0.5, 0.01);
            return spot;
        }
        level.sendParticles(ParticleTypes.CLOUD, spot.x, spot.y + 1.0, spot.z, 90, radius * 0.4, 1.2, radius * 0.4, 0.08);
        level.playSound(null, spot.x, spot.y, spot.z, SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 2.0F, 0.6F);
        for (ServerPlayer player : fighters) {
            if (!player.isCreative() && Math.hypot(player.getX() - spot.x, player.getZ() - spot.z) <= radius
                    && Math.abs(player.getY() - spot.y) < 3.0) {
                player.hurt(level.damageSources().inFire(), config.steamDamage.get().floatValue());
            }
        }
        return null;
    }
}
