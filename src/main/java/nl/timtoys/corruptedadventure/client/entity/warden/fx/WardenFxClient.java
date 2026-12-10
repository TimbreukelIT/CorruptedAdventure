package nl.timtoys.corruptedadventure.client.entity.warden.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenFx;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenInstruction;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3d;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

import java.util.Optional;

/**
 * The client's side of the wardens' keyframe events (MOTION MB-10), set as {@link WardenFx} in client setup. The events
 * come from each viewer's own clip, so a shake or a puff of dust lands on that viewer's frame of the contact, with no
 * packet; the controller already dropped the events a catch-up jumped over.
 * <ul>
 *     <li>{@code shake:<degrees>:<radius>} → {@link WardenShake} (capped at 2° and 16 blocks, user choice Q7);</li>
 *     <li>{@code dust:<count>} → dust of the ground under it, round its feet;</li>
 *     <li>{@code contact} → nothing to see: it marks the frame for the tests and the lint;</li>
 *     <li>a sound keyframe → the sound at the warden, for this viewer only;</li>
 *     <li>a particle keyframe ({@link FxParticle}: {@code id} or {@code id|count}) → at its locator bone (sparks from
 *     the sword, a flash at the eyes), or at its middle without one.</li>
 * </ul>
 * GeckoLib only runs a clip while the model is drawn, so a warden out of view sends no events.
 */
public final class WardenFxClient implements WardenFx {
    static final int MAX_DUST = 48;
    private static final float DEFAULT_SHAKE = 1.0F;
    private static final int DEFAULT_DUST = 8;

    @Override
    public void instruction(SealWarden warden, WardenInstruction instruction) {
        if (!warden.level().isClientSide()) {
            return;
        }
        if (instruction.is(WardenInstruction.SHAKE)) {
            WardenShake.kick(warden.position(), instruction.floatArg(0, DEFAULT_SHAKE),
                    instruction.floatArg(1, WardenShake.MAX_RADIUS));
        } else if (instruction.is(WardenInstruction.DUST)) {
            dust(warden, Mth.clamp((int) instruction.floatArg(0, DEFAULT_DUST), 0, MAX_DUST));
        }
    }

    @Override
    public void sound(SealWarden warden, String soundId, float volume, float pitch) {
        ResourceLocation id = ResourceLocation.tryParse(soundId);
        if (id == null || warden.isSilent() || !warden.level().isClientSide()) {
            return;
        }
        SoundEvent sound = BuiltInRegistries.SOUND_EVENT.getOptional(id)
                .orElseGet(() -> SoundEvent.createVariableRangeEvent(id));
        warden.level().playLocalSound(warden.getX(), warden.getY(), warden.getZ(), sound, warden.getSoundSource(), volume,
                pitch, false);
    }

    @Override
    public void particle(SealWarden warden, String effect, @Nullable String locator) {
        FxParticle spec = FxParticle.parse(effect);
        Level level = warden.level();
        if (spec == null || !level.isClientSide()) {
            return;
        }
        ParticleType<?> type = BuiltInRegistries.PARTICLE_TYPE.get(spec.id());
        if (!(type instanceof SimpleParticleType particle)) {
            return;
        }
        Vec3 at = locate(warden, locator);
        RandomSource random = level.random;
        for (int i = 0; i < spec.count(); i++) {
            level.addParticle(particle, at.x + spread(random, 0.15), at.y + spread(random, 0.15), at.z + spread(random, 0.15),
                    spread(random, 0.03), spread(random, 0.03), spread(random, 0.03));
        }
    }

    /** Dust of the block it stands on, thrown out in a ring round its feet. */
    private static void dust(SealWarden warden, int count) {
        Level level = warden.level();
        BlockState ground = level.getBlockState(BlockPos.containing(warden.getX(), warden.getY() - 0.2, warden.getZ()));
        ParticleOptions particle = ground.isAir() || ground.getRenderShape() == RenderShape.INVISIBLE
                ? ParticleTypes.POOF : new BlockParticleOption(ParticleTypes.BLOCK, ground);
        RandomSource random = level.random;
        double radius = warden.getBbWidth() * 0.5 + 0.3;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            double out = 0.05 + random.nextDouble() * 0.07;
            double r = radius * (0.6 + random.nextDouble() * 0.4);
            level.addParticle(particle, warden.getX() + cos * r, warden.getY() + 0.1, warden.getZ() + sin * r,
                    cos * out, 0.02 + random.nextDouble() * 0.06, sin * out);
        }
    }

    /**
     * Where a locator bone is now: GeckoLib's matrix of the last time this kind of warden was drawn, once the bone is
     * tracked (the first event turns that on and falls back to the bone's height above the feet).
     */
    private static Vec3 locate(SealWarden warden, @Nullable String locator) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        Vec3 base = warden.getPosition(partialTick);
        if (locator != null
                && Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(warden) instanceof GeoEntityRenderer<?> geo) {
            Optional<GeoBone> found = geo.getGeoModel().getBone(locator);
            if (found.isPresent()) {
                GeoBone bone = found.get();
                if (bone.isTrackingMatrices()) {
                    Vector3d local = bone.getLocalPosition();
                    return base.add(local.x, local.y, local.z);
                }
                bone.setTrackingMatrices(true);
                return base.add(0.0, bone.getPivotY() / 16.0, 0.0);
            }
        }
        return base.add(0.0, warden.getBbHeight() * 0.5, 0.0);
    }

    private static double spread(RandomSource random, double half) {
        return (random.nextDouble() * 2.0 - 1.0) * half;
    }
}
