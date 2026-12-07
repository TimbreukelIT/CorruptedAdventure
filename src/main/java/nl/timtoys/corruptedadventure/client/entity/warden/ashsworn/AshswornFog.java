package nl.timtoys.corruptedadventure.client.entity.warden.ashsworn;

import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.client.warden.ClientWardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornArenaChanges;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan;

/**
 * The air in the Ashsworn's arena, read from the arena state the server sends: in the first phase black ash that leaves a few
 * blocks of sight, clear again in the bubbles round the pedestals; thinner ash in the second; pale steam in the third.
 * Only ever brings the fog closer.
 */
public final class AshswornFog {
    private static final float SIGHT_IN_BUBBLE = 28.0F;
    private static final float SIGHT_PHASE_2 = 30.0F;
    private static final float SIGHT_PHASE_3 = 24.0F;
    /** Per tick the shown strength and sight move this share towards their goal. */
    private static final float EASE = 0.08F;

    private static float strength;
    private static float sight = SIGHT_IN_BUBBLE;
    private static float red;
    private static float green;
    private static float blue;

    private AshswornFog() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, true, AshswornFog::onRenderFog);
        gameBus.addListener(EventPriority.LOW, AshswornFog::onComputeFogColor);
        gameBus.addListener(ClientTickEvent.Post.class, event -> tick());
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            strength = 0.0F;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        Vec3 camera = minecraft.gameRenderer.getMainCamera().getPosition();
        ClientWardenArenas.State arena = ClientWardenArenas.of(WardenKind.ASH);
        if (arena == null || arena.status() != WardenArena.Status.FIGHT || !inArena(arena.site(), camera)) {
            strength += (0.0F - strength) * EASE;
            return;
        }
        boolean bubble = arena.phase() == 1 && ServerConfig.SPEC.isLoaded()
                && AshswornArenaChanges.inCleanAir(arena.site(), camera, ServerConfig.ASHSWORN.bubbleRadius.get());
        float wanted = switch (arena.phase()) {
            case 1 -> bubble || !ServerConfig.SPEC.isLoaded() ? SIGHT_IN_BUBBLE : ServerConfig.ASHSWORN.ashSight.get().floatValue();
            case 2 -> SIGHT_PHASE_2;
            default -> SIGHT_PHASE_3;
        };
        boolean steam = arena.phase() >= 3;
        red = steam ? 0.55F : 0.07F;
        green = steam ? 0.57F : 0.05F;
        blue = steam ? 0.60F : 0.045F;
        // Eased in, so the cloud rises with the awakening.
        strength += (1.0F - strength) * EASE * 0.4F;
        sight += (wanted - sight) * EASE * 2.0F;
    }

    private static boolean inArena(WardenSite site, Vec3 point) {
        Vec3 local = site.local(point);
        return local.x * local.x + local.z * local.z <= AshswornArenaPlan.PODIUM_OUTER * AshswornArenaPlan.PODIUM_OUTER
                && local.y > -3.0 && local.y < AshswornArenaPlan.CLEAR_HEIGHT;
    }

    private static boolean unaffected(Camera camera) {
        return camera.getFluidInCamera() != FogType.NONE
                || camera.getEntity() instanceof LivingEntity living && living.hasEffect(MobEffects.BLINDNESS);
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        if (strength < 0.01F || unaffected(event.getCamera())) {
            return;
        }
        float far = Mth.lerp(strength, event.getFarPlaneDistance(), Math.min(sight, event.getFarPlaneDistance()));
        event.setFarPlaneDistance(far);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), far * 0.25F));
        event.setCanceled(true);
    }

    private static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        if (strength < 0.01F || unaffected(event.getCamera())) {
            return;
        }
        event.setRed(Mth.lerp(strength, event.getRed(), red));
        event.setGreen(Mth.lerp(strength, event.getGreen(), green));
        event.setBlue(Mth.lerp(strength, event.getBlue(), blue));
    }
}
