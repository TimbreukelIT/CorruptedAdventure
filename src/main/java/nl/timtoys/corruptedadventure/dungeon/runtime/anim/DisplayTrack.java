package nl.timtoys.corruptedadventure.dungeon.runtime.anim;

import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import nl.timtoys.corruptedadventure.entity.warden.arena.ArenaSnapshot;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One box in motion: a block display on every moving block, driven through the motion's keyframes and gone after the last.
 * Each display carries {@link #TAG} (and {@link ArenaSnapshot#TEMPORARY_TAG}, so a restore sweeps it too); one that is
 * not part of a running track is an orphan and never joins a level again ({@link MechanismAnimator}).
 * <p>
 * Timeline: spawned in the start pose, the first keyframe {@link #LEAD} ticks later (the client knows the start pose by
 * then, or it would jump), the last at {@code LEAD + ticks}; then a closing track runs its settle (the real blocks), and a
 * tick later the displays go, so the client never sees a gap between them and the blocks.
 */
final class DisplayTrack {
    static final String TAG = "corruptedadventure.dungeon_display";
    static final int LEAD = 2;

    final Object owner;
    final BoundingBox box;
    final boolean opening;
    private final Motion motion;
    private final int[] keyframes;
    private final List<Display.BlockDisplay> displays = new ArrayList<>();
    private final Set<UUID> ids = new HashSet<>();
    @Nullable
    private Runnable settle;
    private int age;
    private int next;

    private DisplayTrack(Object owner, BoundingBox box, Motion motion, boolean opening, Runnable settle) {
        this.owner = owner;
        this.box = box;
        this.motion = motion;
        this.opening = opening;
        this.settle = settle;
        this.keyframes = Motion.keyframes(motion.ticks());
    }

    /** Spawns the displays in their start pose; {@code live} learns their ids before they join (or they would be orphans). */
    static DisplayTrack start(ServerLevel level, Object owner, BoundingBox box, Map<BlockPos, BlockState> blocks, Motion motion,
                              boolean opening, Runnable settle, Set<UUID> live) {
        DisplayTrack track = new DisplayTrack(owner, box, motion, opening, settle);
        Transformation pose = motion.pose(opening ? 0.0F : 1.0F);
        blocks.forEach((pos, state) -> {
            Display.BlockDisplay display = EntityType.BLOCK_DISPLAY.create(level);
            if (display == null) {
                return;
            }
            display.setBlockState(state);
            display.moveTo(pos.getX(), pos.getY(), pos.getZ(), 0.0F, 0.0F);
            display.setTransformation(pose);
            display.addTag(TAG);
            display.addTag(ArenaSnapshot.TEMPORARY_TAG);
            live.add(display.getUUID());
            track.ids.add(display.getUUID());
            if (level.addFreshEntity(display)) {
                track.displays.add(display);
            } else {
                live.remove(display.getUUID());
                track.ids.remove(display.getUUID());
            }
        });
        motion.effects(level, box, track.displays.size());
        return track;
    }

    int size() {
        return displays.size();
    }

    Set<UUID> ids() {
        return ids;
    }

    /** One tick further; true once done (the displays are gone). */
    boolean tick(ServerLevel level) {
        age++;
        while (next < keyframes.length && age == LEAD + (next == 0 ? 0 : keyframes[next - 1])) {
            int from = next == 0 ? 0 : keyframes[next - 1];
            int to = keyframes[next];
            float t = motion.ease(to / (float) motion.ticks());
            Transformation pose = motion.pose(opening ? t : 1.0F - t);
            for (Display.BlockDisplay display : displays) {
                if (!display.isRemoved()) {
                    display.setTransformation(pose);
                    display.setTransformationInterpolationDuration(to - from);
                    display.setTransformationInterpolationDelay(0);
                }
            }
            motion.effects(level, box, displays.size());
            next++;
        }
        int end = LEAD + motion.ticks();
        if (age >= end && settle != null) {
            Runnable done = settle;
            settle = null;
            done.run();
        }
        if (age > end) {
            discard(level);
            return true;
        }
        return false;
    }

    /** Ends it now without its settle: the displays go. */
    void stop(ServerLevel level) {
        settle = null;
        discard(level);
    }

    /** Its displays, also those that came back with their chunk as new objects (unloaded and loaded again meanwhile). */
    private void discard(ServerLevel level) {
        displays.forEach(Display.BlockDisplay::discard);
        displays.clear();
        if (level.hasChunksAt(box.minX(), box.minZ(), box.maxX(), box.maxZ())) {
            level.getEntitiesOfClass(Display.BlockDisplay.class, area(box), display -> ids.contains(display.getUUID()))
                    .forEach(Display.BlockDisplay::discard);
        }
    }

    /** Round the box's blocks: a display is a point on its block's corner, which a box search would miss on the low sides. */
    static AABB area(BoundingBox box) {
        return AABB.of(box).inflate(0.5);
    }
}
