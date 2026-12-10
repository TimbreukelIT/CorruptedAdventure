package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import org.jetbrains.annotations.Nullable;

/**
 * The mist of the dungeon regions as particles ({@link MistWisp}), all round the camera or near it, so the cost does
 * not grow with the dungeon:
 * <ul>
 *   <li>{@code veil_low}: a knee-high layer on the ground round you, flowing away from the nearest seep (the river
 *       of the plate, against you as you walk up the gully);</li>
 *   <li>{@code veil_mist}: a few faint wisps hanging in the air, also just inside a mist region ahead of you (the
 *       fog itself only starts when the camera is in it);</li>
 *   <li>{@code veil_seep}: mist flowing out under the closed blocks of the box (the portcullis) towards the nearest
 *       {@code veil_low} region; it reads the blocks in the box each tick, so it stops when the gate opens without
 *       any state of its own;</li>
 *   <li>{@code veil_plume}: a white column from the bottom of the box to its top, seen from {@link #PLUME_RANGE}.</li>
 * </ul>
 * Vanilla's "Particles" option thins all of it. Client only.
 */
final class DungeonParticles {
    /** Soft round blobs of 16 px ({@code textures/particle/dungeon_mist_0..3}, stitched without a particle type). */
    private static final ResourceLocation[] SPRITES = {CorruptedAdventure.id("dungeon_mist_0"),
            CorruptedAdventure.id("dungeon_mist_1"), CorruptedAdventure.id("dungeon_mist_2"),
            CorruptedAdventure.id("dungeon_mist_3")};

    private static final MistWisp.Look KNEE = new MistWisp.Look(0.75F, 120, 0.22F, 0.4F, 0, 0.99F, true);
    private static final MistWisp.Look WISP = new MistWisp.Look(0.7F, 130, 0.12F, 0.5F, 3, 0.98F, true);
    private static final MistWisp.Look SEEP = new MistWisp.Look(0.35F, 90, 0.4F, 1.6F, 0, 0.97F, true);
    private static final MistWisp.Look PLUME = new MistWisp.Look(1.2F, 160, 0.55F, 3.0F, 8, 1.0F, false);

    private static final float KNEE_PER_TICK = 5.0F;
    private static final float KNEE_RADIUS = 14.0F;
    private static final double KNEE_FLOW = 0.015;
    private static final float WISP_PER_TICK = 0.8F;
    private static final float WISP_RADIUS = 9.0F;
    /** Chance per closed column of the seep box per tick. */
    private static final float SEEP_CHANCE = 0.35F;
    private static final double SEEP_RANGE = 48.0;
    private static final double SEEP_FLOW = 0.05;
    /** Seep boxes larger than this many columns are sampled, not read whole. */
    private static final int SEEP_COLUMNS = 64;
    private static final float PLUME_PER_TICK = 1.2F;
    private static final double PLUME_RANGE = 256.0;
    private static final double PLUME_RISE = 0.12;
    /** Blocks scanned down for the ground under a knee-mist spot. */
    private static final int GROUND_SCAN = 14;

    private static final RandomSource RANDOM = RandomSource.create();

    private DungeonParticles() {
    }

    static void tick(@Nullable ClientRegion region, ClientLevel level, Vec3 camera) {
        float share = switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> 1.0F;
            case DECREASED -> 0.5F;
            case MINIMAL -> 0.25F;
        };
        if (region != null && region.profile().mist() == FogProfile.Mist.KNEE) {
            knee(region, level, camera, share);
        }
        for (ClientRegion emitter : ClientDungeons.regions()) {
            switch (emitter.profile().mist()) {
                // Also in a mist region just ahead: the camera fog only starts inside, the wisps show it coming.
                case WISPS -> {
                    if (emitter.distanceSqr(camera) < WISP_RADIUS * WISP_RADIUS) {
                        wisps(emitter, level, camera, share);
                    }
                }
                case SEEP -> {
                    if (emitter.flatDistanceSqr(camera) < SEEP_RANGE * SEEP_RANGE) {
                        seep(emitter, level, share);
                    }
                }
                case PLUME -> {
                    if (emitter.flatDistanceSqr(camera) < PLUME_RANGE * PLUME_RANGE) {
                        plume(emitter, level, share);
                    }
                }
                default -> {
                }
            }
        }
    }

    private static void knee(ClientRegion region, ClientLevel level, Vec3 camera, float share) {
        for (int i = count(KNEE_PER_TICK * share); i > 0; i--) {
            float angle = RANDOM.nextFloat() * Mth.TWO_PI;
            float distance = Mth.sqrt(RANDOM.nextFloat()) * KNEE_RADIUS;
            double x = camera.x + Mth.cos(angle) * distance;
            double z = camera.z + Mth.sin(angle) * distance;
            if (!insideColumns(region.box(), x, z)) {
                continue;
            }
            double ground = ground(level, x, Mth.floor(camera.y) + 2, z,
                    Math.max(region.box().minY(), Mth.floor(camera.y) - GROUND_SCAN));
            if (Double.isNaN(ground)) {
                continue;
            }
            double[] flow = awayFromSeep(x, z);
            add(level, x, ground + 0.1 + RANDOM.nextFloat() * 0.2, z,
                    flow[0] * KNEE_FLOW + jitter(0.004), 0.0, flow[1] * KNEE_FLOW + jitter(0.004), KNEE);
        }
    }

    private static void wisps(ClientRegion region, ClientLevel level, Vec3 camera, float share) {
        for (int i = count(WISP_PER_TICK * share); i > 0; i--) {
            Vec3 at = camera.add(jitter(WISP_RADIUS), jitter(WISP_RADIUS * 0.4), jitter(WISP_RADIUS));
            if (!region.contains(at) || !level.getBlockState(BlockPos.containing(at)).getCollisionShape(level,
                    BlockPos.containing(at)).isEmpty()) {
                continue;
            }
            add(level, at.x, at.y, at.z, jitter(0.006), jitter(0.002), jitter(0.006), WISP);
        }
    }

    private static void seep(ClientRegion seep, ClientLevel level, float share) {
        BoundingBox box = seep.box();
        boolean alongX = box.getXSpan() <= box.getZSpan();
        int out = outward(seep, alongX);
        int columns = box.getXSpan() * box.getZSpan();
        int reads = Math.min(columns, SEEP_COLUMNS);
        for (int i = 0; i < reads; i++) {
            int index = columns <= SEEP_COLUMNS ? i : RANDOM.nextInt(columns);
            int x = box.minX() + index % box.getXSpan();
            int z = box.minZ() + index / box.getXSpan();
            if (RANDOM.nextFloat() >= SEEP_CHANCE * share
                    || level.getBlockState(new BlockPos(x, box.minY(), z)).isAir()) {
                continue;
            }
            int side = out != 0 ? out : RANDOM.nextBoolean() ? 1 : -1;
            double dx = alongX ? side : 0.0;
            double dz = alongX ? 0.0 : side;
            add(level, x + 0.5 + dx * 0.7 + (alongX ? 0.0 : jitter(0.4)), box.minY() + 0.05 + RANDOM.nextFloat() * 0.3,
                    z + 0.5 + dz * 0.7 + (alongX ? jitter(0.4) : 0.0),
                    dx * (SEEP_FLOW + jitter(0.015)) + (alongX ? 0.0 : jitter(0.01)), 0.0,
                    dz * (SEEP_FLOW + jitter(0.015)) + (alongX ? jitter(0.01) : 0.0), SEEP);
        }
    }

    private static void plume(ClientRegion plume, ClientLevel level, float share) {
        BoundingBox box = plume.box();
        int height = Math.max(1, box.getYSpan());
        for (int i = count(PLUME_PER_TICK * share); i > 0; i--) {
            double x = box.minX() + RANDOM.nextDouble() * box.getXSpan();
            double z = box.minZ() + RANDOM.nextDouble() * box.getZSpan();
            double rise = PLUME_RISE * (0.85 + RANDOM.nextFloat() * 0.3);
            int lifetime = Mth.clamp((int) (height / rise), 40, 600);
            add(level, x, box.minY() + RANDOM.nextFloat() * 1.5, z, jitter(0.01), rise, jitter(0.01), PLUME, lifetime);
        }
    }

    /**
     * The top of the first solid block (or fluid surface) under {@code (x, z)} from {@code fromY} down to {@code minY},
     * after at least one open block (so a spot inside a ceiling finds the floor below it); NaN if none.
     */
    private static double ground(ClientLevel level, double x, int fromY, double z, int minY) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(Mth.floor(x), fromY, Mth.floor(z));
        boolean open = false;
        for (int y = fromY; y >= minY; y--) {
            pos.setY(y);
            BlockState state = level.getBlockState(pos);
            FluidState fluid = state.getFluidState();
            if (!fluid.isEmpty()) {
                if (open) {
                    return y + fluid.getHeight(level, pos);
                }
                continue;
            }
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (shape.isEmpty()) {
                open = true;
            } else if (open) {
                return y + shape.max(Direction.Axis.Y);
            }
        }
        return Double.NaN;
    }

    /** Horizontal unit vector away from the nearest seep, or (0, 0) without one. */
    private static double[] awayFromSeep(double x, double z) {
        ClientRegion nearest = nearest(FogProfile.Mist.SEEP, x, z);
        if (nearest == null) {
            return new double[]{0.0, 0.0};
        }
        double dx = x - nearest.centreX();
        double dz = z - nearest.centreZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        return length < 1.0e-3 ? new double[]{0.0, 0.0} : new double[]{dx / length, dz / length};
    }

    /** The side (+1, −1) of the seep's thin axis that faces the nearest knee-mist region, or 0 (both) without one. */
    private static int outward(ClientRegion seep, boolean alongX) {
        ClientRegion low = nearest(FogProfile.Mist.KNEE, seep.centreX(), seep.centreZ());
        if (low == null) {
            return 0;
        }
        double delta = alongX ? low.centreX() - seep.centreX() : low.centreZ() - seep.centreZ();
        return delta > 0.5 ? 1 : delta < -0.5 ? -1 : 0;
    }

    @Nullable
    private static ClientRegion nearest(FogProfile.Mist mist, double x, double z) {
        ClientRegion best = null;
        double bestDistance = Double.MAX_VALUE;
        for (ClientRegion region : ClientDungeons.regions()) {
            if (region.profile().mist() == mist) {
                double dx = region.centreX() - x;
                double dz = region.centreZ() - z;
                double distance = dx * dx + dz * dz;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = region;
                }
            }
        }
        return best;
    }

    private static boolean insideColumns(BoundingBox box, double x, double z) {
        return x >= box.minX() && x < box.maxX() + 1 && z >= box.minZ() && z < box.maxZ() + 1;
    }

    private static void add(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                            MistWisp.Look look) {
        add(level, x, y, z, xd, yd, zd, look, look.lifetime() + RANDOM.nextInt(look.lifetime() / 2 + 1)
                - look.lifetime() / 4);
    }

    private static void add(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                            MistWisp.Look look, int lifetime) {
        Minecraft minecraft = Minecraft.getInstance();
        TextureAtlas atlas = (TextureAtlas) minecraft.getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES);
        TextureAtlasSprite sprite = atlas.getSprite(SPRITES[RANDOM.nextInt(SPRITES.length)]);
        minecraft.particleEngine.add(new MistWisp(level, x, y, z, xd, yd, zd, look, 0.8F + RANDOM.nextFloat() * 0.4F,
                lifetime, 0.92F + RANDOM.nextFloat() * 0.08F, sprite));
    }

    /** {@code rate} rounded up or down at random, so 0.6 a tick is 0.6 a tick on average. */
    private static int count(float rate) {
        int whole = (int) rate;
        return whole + (RANDOM.nextFloat() < rate - whole ? 1 : 0);
    }

    private static double jitter(double spread) {
        return (RANDOM.nextDouble() - 0.5) * 2.0 * spread;
    }
}
