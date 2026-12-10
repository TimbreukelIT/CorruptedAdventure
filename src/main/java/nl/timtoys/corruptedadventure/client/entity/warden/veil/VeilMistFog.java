package nl.timtoys.corruptedadventure.client.entity.warden.veil;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilAction;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilWardenMotion;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

/**
 * Phase 2 of The Veil Warden: the courtyard fills with white mist. You see a few blocks; in the light of a seal pedestal
 * the mist opens up, and when its lantern flares before a strike it thins for that moment, so the blow can be read.
 * Everything comes from the synced warden; only ever brings the fog closer.
 */
public final class VeilMistFog {
    private static final float RED = 0.80F;
    private static final float GREEN = 0.82F;
    private static final float BLUE = 0.85F;
    /** Far plane per block of "sight": things at the sight distance are still half there. */
    private static final float FAR_PER_SIGHT = 2.3F;
    private static final float CIRCLE_FAR = 18.0F;
    private static final float FLARE_FAR = 12.0F;
    private static final float EASE = 0.04F;

    private static float amount;
    private static float previousAmount;
    private static float far = CIRCLE_FAR;
    private static float previousFar = CIRCLE_FAR;

    private VeilMistFog() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EventPriority.LOWEST, true, VeilMistFog::onRenderFog);
        gameBus.addListener(EventPriority.LOW, VeilMistFog::onComputeFogColor);
        gameBus.addListener(ClientTickEvent.Post.class, event -> tick());
    }

    private static void tick() {
        previousAmount = amount;
        previousFar = far;
        TheVeilWarden warden = mistMaker();
        float wanted = warden == null ? 0.0F : 1.0F;
        amount += Mth.clamp(wanted - amount, -EASE, EASE);
        if (warden == null) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        float target = (float) (ServerConfig.VEIL_WARDEN.mistSight.get() * FAR_PER_SIGHT);
        if (inCircle(warden, player.position())) {
            target = CIRCLE_FAR;
        } else if (warden.action() == VeilAction.STRIKE && warden.actionTicks() < VeilWardenMotion.STRIKE.activeStart()) {
            target = FLARE_FAR;
        }
        far += (target - far) * 0.2F;
    }

    private static TheVeilWarden mistMaker() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        LocalPlayer player = minecraft.player;
        if (level == null || player == null) {
            amount = 0.0F;
            return null;
        }
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof TheVeilWarden warden && warden.isAlive() && warden.state() == WardenState.ACTIVE
                    && warden.shownPhase() == 2 && inCourt(warden, player.position())) {
                return warden;
            }
        }
        return null;
    }

    private static boolean inCourt(TheVeilWarden warden, Vec3 at) {
        Vec3 centre = Vec3.atBottomCenterOf(warden.courtCentre());
        return Math.abs(at.x - centre.x) <= VeilCloisterLayout.WALL && Math.abs(at.z - centre.z) <= VeilCloisterLayout.WALL
                && Math.abs(at.y - centre.y) <= 14.0;
    }

    private static boolean inCircle(TheVeilWarden warden, Vec3 at) {
        Vec3 centre = Vec3.atBottomCenterOf(warden.courtCentre());
        double dx = Math.abs(at.x - centre.x) - VeilCloisterLayout.PEDESTAL;
        double dz = Math.abs(at.z - centre.z) - VeilCloisterLayout.PEDESTAL;
        double radius = ServerConfig.VEIL_WARDEN.sightCircleRadius.get();
        return dx * dx + dz * dz <= radius * radius;
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        float shown = Mth.lerp((float) event.getPartialTick(), previousAmount, amount);
        if (shown <= 0.0F) {
            return;
        }
        float currentFar = event.getFarPlaneDistance();
        float wanted = Mth.lerp((float) event.getPartialTick(), previousFar, far);
        float newFar = Mth.lerp(shown, currentFar, Math.min(currentFar, wanted));
        float newNear = Mth.lerp(shown, event.getNearPlaneDistance(), Math.min(event.getNearPlaneDistance(), wanted * 0.12F));
        event.setFarPlaneDistance(newFar);
        event.setNearPlaneDistance(Math.min(newNear, newFar));
        // Applied only when cancelled.
        event.setCanceled(true);
    }

    private static void onComputeFogColor(ViewportEvent.ComputeFogColor event) {
        float shown = Mth.lerp((float) event.getPartialTick(), previousAmount, amount);
        if (shown <= 0.0F || !(event.getCamera().getEntity().level() instanceof ClientLevel level)) {
            return;
        }
        float light = Math.max(0.35F, level.getSkyDarken((float) event.getPartialTick()));
        event.setRed(Mth.lerp(shown, event.getRed(), RED * light));
        event.setGreen(Mth.lerp(shown, event.getGreen(), GREEN * light));
        event.setBlue(Mth.lerp(shown, event.getBlue(), BLUE * light));
    }
}
