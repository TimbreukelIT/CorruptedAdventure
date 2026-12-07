package nl.timtoys.corruptedadventure.client.entity.warden.unbound;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import nl.timtoys.corruptedadventure.client.warden.ClientWardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWarden;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import org.joml.Vector3f;

/**
 * The air of The Chained Pit on the client: while a fight runs a green fog over the pit that thickens below the
 * platforms; and the poison mist with its glitch specks drifting down there, asleep or awake, around the warden.
 */
final class UnboundPitAtmosphere {
    private static final float RED = 0.17F;
    private static final float GREEN = 0.24F;
    private static final float BLUE = 0.09F;
    private static final float FIGHT_VISIBILITY = 72.0F;
    private static final float DEEP_VISIBILITY = 14.0F;
    private static final float EASE = 1.0F / 40.0F;
    private static final int MIST_PER_TICK = 12;

    private static final ParticleOptions MIST = new DustParticleOptions(new Vector3f(0.36F, 0.50F, 0.12F), 4.0F);
    private static final ParticleOptions[] GLITCH = {
            new DustParticleOptions(new Vector3f(1.0F, 0.18F, 0.88F), 1.0F),
            new DustParticleOptions(new Vector3f(0.18F, 0.94F, 1.0F), 1.0F),
            new DustParticleOptions(new Vector3f(0.61F, 1.0F, 0.23F), 1.0F)};

    private static float strength;

    private UnboundPitAtmosphere() {
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(ClientTickEvent.Post.class, event -> tick());
        gameBus.addListener(EventPriority.LOWEST, true, UnboundPitAtmosphere::onRenderFog);
        gameBus.addListener(EventPriority.LOW, UnboundPitAtmosphere::onFogColor);
    }

    private static void tick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            strength = 0.0F;
            return;
        }
        if (minecraft.isPaused()) {
            return;
        }
        ClientWardenArenas.State state = ClientWardenArenas.of(WardenKind.UNBOUND);
        boolean inFight = state != null && state.status() == WardenArena.Status.FIGHT
                && overPit(state, minecraft.player.position());
        strength = Mth.approach(strength, inFight ? 1.0F : 0.0F, EASE);
        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof UnboundWarden warden) {
                // Asleep he sits in the middle; in a fight the server tells where the middle is.
                Vec3 centre = warden.state() != WardenState.SLEEPING && state != null
                        ? Vec3.atBottomCenterOf(state.site().origin()) : warden.position();
                spawnMist(level, centre);
            }
        }
    }

    private static void spawnMist(ClientLevel level, Vec3 centre) {
        RandomSource random = level.random;
        for (int i = 0; i < MIST_PER_TICK; i++) {
            double radius = Math.sqrt(random.nextDouble()) * (ChainedPitLayout.PIT_RADIUS - 1.0);
            double angle = random.nextDouble() * Math.PI * 2.0;
            double x = centre.x + Math.cos(angle) * radius;
            double z = centre.z + Math.sin(angle) * radius;
            level.addAlwaysVisibleParticle(MIST, true, x, centre.y - 11.0 + random.nextDouble() * 3.0, z, 0.0, 0.01, 0.0);
            if (random.nextInt(4) == 0) {
                level.addAlwaysVisibleParticle(GLITCH[random.nextInt(GLITCH.length)], true, x,
                        centre.y - 16.0 + random.nextDouble() * 8.0, z, 0.0, 0.0, 0.0);
            }
        }
    }

    private static boolean overPit(ClientWardenArenas.State state, Vec3 position) {
        Vec3 local = state.site().local(position);
        double reach = ChainedPitLayout.PIT_RADIUS + ChainedPitLayout.EDGE_RAGGED;
        return local.x * local.x + local.z * local.z <= reach * reach;
    }

    private static void onRenderFog(ViewportEvent.RenderFog event) {
        if (strength <= 0.0F || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        float far = event.getFarPlaneDistance();
        float visibility = FIGHT_VISIBILITY;
        ClientWardenArenas.State state = ClientWardenArenas.of(WardenKind.UNBOUND);
        if (state != null) {
            double below = state.site().origin().getY() - event.getCamera().getPosition().y;
            visibility = Mth.lerp(Mth.clamp((float) below / 8.0F, 0.0F, 1.0F), FIGHT_VISIBILITY, DEEP_VISIBILITY);
        }
        if (visibility >= far) {
            return;
        }
        float shown = Mth.lerp(strength, far, visibility);
        event.setFarPlaneDistance(shown);
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), shown * 0.25F));
        event.setCanceled(true);
    }

    private static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (strength <= 0.0F || event.getCamera().getFluidInCamera() != FogType.NONE) {
            return;
        }
        float share = strength * 0.8F;
        event.setRed(Mth.lerp(share, event.getRed(), RED));
        event.setGreen(Mth.lerp(share, event.getGreen(), GREEN));
        event.setBlue(Mth.lerp(share, event.getBlue(), BLUE));
    }
}
