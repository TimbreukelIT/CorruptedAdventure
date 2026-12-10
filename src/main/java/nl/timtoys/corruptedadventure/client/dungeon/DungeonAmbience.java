package nl.timtoys.corruptedadventure.client.dungeon;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * The sound of the dungeon region round the camera: its loop (the region's own ambient, else its profile's) fades in
 * over {@link #FADE_TICKS} and out again when you leave; two regions with the same loop keep one playing. Profiles with
 * drips add a distant drop now and then, somewhere round you. Vanilla sounds only (D6 question 2 = a). Client only.
 */
final class DungeonAmbience {
    static final int FADE_TICKS = 40;
    /** A region's own loop (the server chose it) at this volume and pitch. */
    private static final float OWN_VOLUME = 0.5F;
    /** A loop that should play but is not active after this long was stopped by the game (a reload, a new level). */
    private static final int GRACE_TICKS = 20;
    private static final int DRIP_MIN_TICKS = 60;
    private static final int DRIP_SPREAD_TICKS = 100;

    private static final Map<ResourceLocation, Loop> LOOPS = new HashMap<>();
    private static final RandomSource RANDOM = RandomSource.create();
    private static int dripIn = DRIP_MIN_TICKS;

    private DungeonAmbience() {
    }

    static void tick(@Nullable ClientRegion region, Vec3 camera) {
        SoundManager sounds = Minecraft.getInstance().getSoundManager();
        ResourceLocation wanted = region == null ? null : region.loop();
        if (wanted != null && !LOOPS.containsKey(wanted)) {
            boolean own = region.ambient() != null;
            Loop loop = new Loop(wanted, own ? OWN_VOLUME : region.profile().ambientVolume(),
                    own ? 1.0F : region.profile().ambientPitch());
            LOOPS.put(wanted, loop);
            sounds.play(loop);
        }
        for (Iterator<Loop> it = LOOPS.values().iterator(); it.hasNext(); ) {
            Loop loop = it.next();
            loop.target = loop.id.equals(wanted) ? loop.max : 0.0F;
            if (loop.isStopped() || ++loop.watched > GRACE_TICKS && !sounds.isActive(loop)) {
                it.remove();
            }
        }
        // The client tick runs on behind the pause menu: a new drop would start there (pausing only holds the sounds
        // already playing).
        if (region != null && region.profile().drips() && !Minecraft.getInstance().isPaused() && --dripIn <= 0) {
            dripIn = DRIP_MIN_TICKS + RANDOM.nextInt(DRIP_SPREAD_TICKS);
            drip(sounds, camera);
        }
    }

    /** One drop 6–14 blocks away, a little above or below. */
    private static void drip(SoundManager sounds, Vec3 camera) {
        float angle = RANDOM.nextFloat() * Mth.TWO_PI;
        float distance = 6.0F + RANDOM.nextFloat() * 8.0F;
        double x = camera.x + Mth.cos(angle) * distance;
        double y = camera.y - 2.0 + RANDOM.nextFloat() * 4.0;
        double z = camera.z + Mth.sin(angle) * distance;
        sounds.play(new SimpleSoundInstance(SoundEvents.POINTED_DRIPSTONE_DRIP_WATER, SoundSource.AMBIENT,
                0.3F + RANDOM.nextFloat() * 0.2F, 0.8F + RANDOM.nextFloat() * 0.3F, RANDOM, x, y, z));
    }

    /** Stops every loop at once (logging out, no level). */
    static void clear() {
        if (LOOPS.isEmpty()) {
            return;
        }
        LOOPS.values().forEach(Loop::end);
        LOOPS.clear();
    }

    /** A loop round the listener whose volume follows {@link #target}, {@link #FADE_TICKS} from silence to full. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final ResourceLocation id;
        private final float max;
        private float target;
        /** Ticks since it was started, counted by us: the sound engine never ticks a sound that failed to start. */
        private int watched;

        Loop(ResourceLocation id, float max, float pitch) {
            super(SoundEvent.createVariableRangeEvent(id), SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.id = id;
            this.max = max;
            this.target = max;
            this.looping = true;
            this.delay = 0;
            this.volume = 0.0F;
            this.pitch = pitch;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            float step = Math.max(max, 0.01F) / FADE_TICKS;
            volume += Mth.clamp(target - volume, -step, step);
            if (target <= 0.0F && volume <= 0.0F) {
                stop();
            }
        }

        void end() {
            stop();
        }
    }
}
