package nl.timtoys.corruptedadventure.dungeon.runtime.anim;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import nl.timtoys.corruptedadventure.config.ServerConfig;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Moving dungeon mechanisms (decision 37: block swap + display animation, never a platform that carries anyone). The state
 * is already saved when a mechanism moves; this only shows the way. Opening: the real blocks are gone first (the gap is
 * open at once), displays of them move away. Closing: displays move in, the real blocks follow at the end. Vanilla block
 * displays, interpolated by the client between keyframes; light changes only with the real blocks, at the start or the end.
 * <p>
 * A restart in the middle loses the running tracks: their displays are orphans, which never join a level again (on chunk
 * load) and are swept when the mechanism is applied again after loading ({@link #stop}). A display that unloads with its
 * chunk mid-way comes back as a new object no track drives, so it never joins either. Server thread.
 */
public final class MechanismAnimator {
    /** Every animation display carries this tag. */
    public static final String DISPLAY_TAG = DisplayTrack.TAG;

    private static final Map<ResourceKey<Level>, List<DisplayTrack>> TRACKS = new HashMap<>();
    /** The displays of running tracks; a tagged display not in here is an orphan. */
    private static final Set<UUID> LIVE = new HashSet<>();

    private MechanismAnimator() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(MechanismAnimator::onLevelTick);
        gameBus.addListener(MechanismAnimator::onJoin);
        gameBus.addListener(MechanismAnimator::onServerStopped);
    }

    /**
     * Shows {@code blocks} (world position → the state shown) moving away ({@code opening}: the caller has already taken
     * the real blocks away) or into place (closing: {@code settle} puts the real blocks there at the end, unless the track
     * is stopped first). {@code owner} groups the tracks of one dungeon under its display budget. False (nothing shown)
     * without blocks or over the budget: the caller then works instantly.
     */
    public static boolean play(ServerLevel level, Object owner, BoundingBox box, Map<BlockPos, BlockState> blocks, Motion motion,
                               boolean opening, Runnable settle) {
        stop(level, box);
        if (blocks.isEmpty()) {
            return false;
        }
        List<DisplayTrack> tracks = TRACKS.computeIfAbsent(level.dimension(), key -> new ArrayList<>());
        int busy = 0;
        for (DisplayTrack track : tracks) {
            if (track.owner.equals(owner)) {
                busy += track.size();
            }
        }
        if (busy + blocks.size() > ServerConfig.DUNGEONS.maxActiveDisplays.get()) {
            return false;
        }
        tracks.add(DisplayTrack.start(level, owner, box, blocks, motion, opening, settle, LIVE));
        return true;
    }

    /** A track of exactly this box is running in this direction. */
    public static boolean isPlaying(ServerLevel level, BoundingBox box, boolean opening) {
        List<DisplayTrack> tracks = TRACKS.get(level.dimension());
        if (tracks != null) {
            for (DisplayTrack track : tracks) {
                if (track.box.equals(box) && track.opening == opening) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * The box is put in a state at once (after loading, at a reset, or before another animation): a track over it ends
     * without its settle, and orphaned displays in it (from before a restart) go.
     */
    public static void stop(ServerLevel level, BoundingBox box) {
        end(level, track -> track.box.intersects(box));
        if (level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
            level.getEntitiesOfClass(Display.BlockDisplay.class, DisplayTrack.area(box), MechanismAnimator::isOrphan)
                    .forEach(Display.BlockDisplay::discard);
        }
    }

    /** Every track of {@code owner} ends without its settle: its dungeon is forgotten or loaded again. */
    public static void stopAll(ServerLevel level, Object owner) {
        end(level, track -> track.owner.equals(owner));
    }

    private static void end(ServerLevel level, Predicate<DisplayTrack> which) {
        List<DisplayTrack> tracks = TRACKS.get(level.dimension());
        if (tracks != null) {
            tracks.removeIf(track -> {
                if (which.test(track)) {
                    track.stop();
                    LIVE.removeAll(track.ids());
                    return true;
                }
                return false;
            });
        }
    }

    /** Displays of running tracks in this level. */
    public static int active(ServerLevel level) {
        List<DisplayTrack> tracks = TRACKS.get(level.dimension());
        return tracks == null ? 0 : tracks.stream().mapToInt(DisplayTrack::size).sum();
    }

    /** As a restart would: the box's track is forgotten mid-way, its displays stay behind as orphans (tests). */
    public static void forget(ServerLevel level, BoundingBox box) {
        List<DisplayTrack> tracks = TRACKS.get(level.dimension());
        if (tracks != null) {
            tracks.removeIf(track -> {
                if (track.box.intersects(box)) {
                    LIVE.removeAll(track.ids());
                    return true;
                }
                return false;
            });
        }
    }

    private static boolean isOrphan(Display.BlockDisplay display) {
        return display.getTags().contains(DisplayTrack.TAG) && !LIVE.contains(display.getUUID());
    }

    private static void onLevelTick(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        List<DisplayTrack> tracks = TRACKS.get(level.dimension());
        // Frozen (/tick freeze): the client's displays stand still, so do the tracks.
        if (tracks == null || tracks.isEmpty() || !level.tickRateManager().runsNormally()) {
            return;
        }
        // A settle may start or stop tracks: tick a copy, skip what was stopped meanwhile.
        for (DisplayTrack track : List.copyOf(tracks)) {
            if (tracks.contains(track) && track.tick(level)) {
                tracks.remove(track);
                LIVE.removeAll(track.ids());
            }
        }
    }

    /**
     * An orphan (saved with its chunk mid-way, or left by a crash) never comes back; nor does a live one loaded from disk (its
     * chunk unloaded and loaded again mid-way): that is a new object, and its track only drives the old one.
     */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() && event.getEntity() instanceof Display.BlockDisplay display
                && (isOrphan(display) || event.loadedFromDisk() && display.getTags().contains(DisplayTrack.TAG))) {
            event.setCanceled(true);
        }
    }

    private static void onServerStopped(ServerStoppedEvent event) {
        TRACKS.clear();
        LIVE.clear();
    }
}
