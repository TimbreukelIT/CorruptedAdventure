package nl.timtoys.corruptedadventure.dungeon.runtime.anim;

import com.mojang.math.Transformation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MotionTest {
    private static final float EPS = 1.0E-5F;

    @Test
    void readsTheThreeForms() {
        assertEquals(Optional.of(new Motion.Slide(new Vec3(0, 5, 0), 40)), Motion.parse("slide:0,5,0:40"));
        assertEquals(Optional.of(new Motion.Dissolve(30)), Motion.parse("dissolve:30"));
        assertEquals(Optional.of(new Motion.Sink(6, 30)), Motion.parse(" sink:6:30 "));
        assertEquals(Optional.of(new Motion.Slide(new Vec3(0, 4.5, -1), 20)), Motion.parse("slide:0,4.5,-1:20"));
    }

    @Test
    void refusesWhatItCannotPlay() {
        for (String bad : List.of("", "slide", "slide:0,5:40", "slide:0,0,0:40", "slide:0,17,0:40", "slide:a,b,c:40",
                "dissolve:7", "dissolve:201", "dissolve", "sink:0:30", "sink:17:30", "sink:6", "spin:40", "slide:0,5,0:40:1")) {
            assertEquals(Optional.empty(), Motion.parse(bad), bad);
        }
    }

    @Test
    void keyframesAreShortAndEndOnTime() {
        for (int ticks = Motion.MIN_TICKS; ticks <= Motion.MAX_TICKS; ticks++) {
            int[] ends = Motion.keyframes(ticks);
            assertTrue(ends.length >= 2, "at least two keyframes for " + ticks);
            assertEquals(ticks, ends[ends.length - 1], "the last ends on time");
            int before = 0;
            for (int end : ends) {
                int length = end - before;
                assertTrue(length >= 4 && length <= Motion.FRAME_TICKS, ticks + ": keyframe of " + length + " ticks");
                before = end;
            }
        }
        assertEquals(4, Motion.keyframes(40).length, "a 40 tick portcullis: four keyframes of 10");
    }

    @Test
    void everyEaseRunsFromZeroToOneWithoutGoingBack() {
        for (Motion motion : List.of(new Motion.Slide(new Vec3(0, 5, 0), 40), new Motion.Dissolve(30), new Motion.Sink(6, 30))) {
            assertEquals(0.0F, motion.ease(0.0F), EPS);
            assertEquals(1.0F, motion.ease(1.0F), EPS);
            float before = 0.0F;
            for (int i = 1; i <= 100; i++) {
                float now = motion.ease(i / 100.0F);
                assertTrue(now >= before, motion + " goes back at " + i);
                before = now;
            }
        }
    }

    @Test
    void posesGoFromInPlaceToGone() {
        Motion slide = new Motion.Slide(new Vec3(0, 5, 0), 40);
        assertVector(new Vector3f(), slide.pose(0.0F).getTranslation());
        assertVector(new Vector3f(0, 5, 0), slide.pose(1.0F).getTranslation());
        assertVector(new Vector3f(0, -6, 0), new Motion.Sink(6, 30).pose(1.0F).getTranslation());

        Motion dissolve = new Motion.Dissolve(30);
        assertVector(new Vector3f(1, 1, 1), dissolve.pose(0.0F).getScale());
        assertVector(new Vector3f(), dissolve.pose(0.0F).getTranslation());
        for (float away : new float[]{0.25F, 0.5F, 1.0F}) {
            Transformation pose = dissolve.pose(away);
            float scale = pose.getScale().x();
            assertTrue(scale >= Motion.Dissolve.MIN_SCALE, "never quite 0");
            // The middle of the block stays where it is.
            assertEquals(0.5F, pose.getTranslation().x() + scale / 2.0F, EPS);
        }
    }

    @Test
    void aSlideTurnsWithTheSiteAsBlocksDo() {
        BlockPos local = new BlockPos(2, 3, -1);
        Motion slide = new Motion.Slide(Vec3.atLowerCornerOf(local), 40);
        for (Rotation rotation : Rotation.values()) {
            BlockPos turned = local.rotate(rotation);
            assertEquals(new Motion.Slide(Vec3.atLowerCornerOf(turned), 40), slide.rotated(rotation), rotation.name());
        }
        assertEquals(new Motion.Sink(6, 30), new Motion.Sink(6, 30).rotated(Rotation.CLOCKWISE_90));
    }

    private static void assertVector(Vector3f expected, Vector3f actual) {
        assertEquals(expected.x(), actual.x(), EPS);
        assertEquals(expected.y(), actual.y(), EPS);
        assertEquals(expected.z(), actual.z(), EPS);
    }
}
