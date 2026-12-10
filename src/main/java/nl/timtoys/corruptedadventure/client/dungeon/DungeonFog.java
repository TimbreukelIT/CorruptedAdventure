package nl.timtoys.corruptedadventure.client.dungeon;

import com.mojang.blaze3d.shaders.FogShape;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The fog of the dungeon region round the camera ({@link ClientDungeons}): far plane from the region's density and the
 * lamps' thinning ({@link FogMath}), a white-grey colour dimmed with the light at the camera (dark passages ash grey,
 * by a lamp pale). Strength and far plane ease over about a second, so a region border never jumps. Runs at
 * {@link EventPriority#LOW}, after the ring weather and before the arena's and the Lost Keeper's mist (lowest), and only
 * ever brings the planes closer: with other fog the thickest wins. A sphere, so a shaft is as misty as a passage. Not
 * under water, in lava or blind. Client only.
 */
final class DungeonFog {
    /** White-grey, a touch cool (the Veil arena's mist); multiplied by the brightness. */
    private static final float RED = 0.80F;
    private static final float GREEN = 0.82F;
    private static final float BLUE = 0.85F;
    /** The sky fog lies this much further out than the ground's. */
    private static final float SKY_FACTOR = 2.0F;
    /** Share per tick the brightness moves towards the light at the camera: walking past a lamp never flickers. */
    private static final float LIGHT_EASE = 0.1F;

    private static float amount;
    private static float previousAmount;
    private static float far = 64.0F;
    private static float previousFar = 64.0F;
    private static float nearShare;
    private static float colourShare;
    private static float brightness = FogMath.DARK;
    private static float previousBrightness = FogMath.DARK;

    private DungeonFog() {
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOW, true, DungeonFog::onRenderFog);
        gameBus.addListener(EventPriority.LOW, DungeonFog::onComputeFogColor);
    }

    static void tick(@Nullable ClientRegion region, ClientLevel level, Vec3 camera) {
        previousAmount = amount;
        previousFar = far;
        previousBrightness = brightness;
        FogProfile profile = region == null ? null : region.profile();
        boolean on = profile != null && profile.fog();
        if (on) {
            float target = FogMath.far(region.density(), ClientDungeons.thinning(region)) * profile.farFactor();
            if (amount <= 0.0F) {
                // Not shown yet: start at the region's own fog and let the strength bring it in.
                far = target;
                previousFar = target;
                nearShare = profile.nearShare();
                colourShare = profile.colourShare();
            } else {
                far = FogMath.approach(far, target);
                nearShare = FogMath.approach(nearShare, profile.nearShare());
                colourShare = FogMath.approach(colourShare, profile.colourShare());
            }
        }
        amount = FogMath.step(amount, on ? 1.0F : 0.0F);
        if (amount > 0.0F) {
            BlockPos at = BlockPos.containing(camera);
            float block = level.getBrightness(LightLayer.BLOCK, at) / 15.0F;
            float sky = level.getBrightness(LightLayer.SKY, at) / 15.0F * level.getSkyDarken(1.0F);
            float target = FogMath.brightness(Math.max(block, sky));
            if (previousAmount <= 0.0F) {
                brightness = target;
                previousBrightness = target;
            } else {
                brightness += (target - brightness) * LIGHT_EASE;
            }
        }
    }

    private static boolean clearView(Camera camera) {
        if (camera.getFluidInCamera() != FogType.NONE) {
            return false;
        }
        return !(camera.getEntity() instanceof LivingEntity living)
                || !living.hasEffect(MobEffects.BLINDNESS) && !living.hasEffect(MobEffects.DARKNESS);
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        float partial = (float) event.getPartialTick();
        float shown = Mth.lerp(partial, previousAmount, amount);
        if (shown <= 0.0F || !clearView(event.getCamera())) {
            return;
        }
        boolean sky = event.getMode() == FogRenderer.FogMode.FOG_SKY;
        float ours = Mth.lerp(partial, previousFar, far) * (sky ? SKY_FACTOR : 1.0F);
        float currentFar = event.getFarPlaneDistance();
        float currentNear = event.getNearPlaneDistance();
        float newFar = FogMath.combine(currentFar, ours, shown);
        float newNear = FogMath.combine(currentNear, ours * nearShare, shown);
        if (newFar >= currentFar && newNear >= currentNear) {
            return;
        }
        event.setFarPlaneDistance(newFar);
        event.setNearPlaneDistance(Math.min(newNear, newFar));
        if (!sky) {
            event.setFogShape(FogShape.SPHERE);
        }
        // Applied only when cancelled.
        event.setCanceled(true);
    }

    private static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        float partial = (float) event.getPartialTick();
        float shown = Mth.lerp(partial, previousAmount, amount) * colourShare;
        if (shown <= 0.0F || !clearView(event.getCamera())) {
            return;
        }
        float light = Mth.lerp(partial, previousBrightness, brightness);
        event.setRed(Mth.lerp(shown, event.getRed(), RED * light));
        event.setGreen(Mth.lerp(shown, event.getGreen(), GREEN * light));
        event.setBlue(Mth.lerp(shown, event.getBlue(), BLUE * light));
    }
}
