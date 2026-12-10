package nl.timtoys.corruptedadventure.dungeon.runtime.anim;

import com.mojang.math.Transformation;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.Optional;

/**
 * How a mechanism's blocks get out of the way ({@code args.anim} of a swap, decision 37): the pose of each block's display
 * at every point of the way, {@code away} 0 = in place (closed) to 1 = gone (open). Only the display transformation moves:
 * the entities stay on their blocks, so they are lit by the opened gap and may pass into the wall or floor (hidden there).
 * Text forms: {@code slide:x,y,z:ticks} (plan frame), {@code dissolve:ticks}, {@code sink:depth:ticks}.
 */
public sealed interface Motion permits Motion.Slide, Motion.Dissolve, Motion.Sink {
    int MIN_TICKS = 8;
    int MAX_TICKS = 200;
    /** Longest keyframe: one data update per display per keyframe, the client interpolates linearly in between. */
    int FRAME_TICKS = 10;
    /** Farthest a slide or sink moves, in blocks. */
    int MAX_DISTANCE = 16;

    /** Ticks from the first keyframe to the last. */
    int ticks();

    /** Progress in time (0–1) → how far away (0–1); the same curve both ways, so closing runs it backwards. */
    float ease(float t);

    /** The display transformation at {@code away} (block space: the block fills 0–1 on each axis). */
    Transformation pose(float away);

    /** In the frame of a site turned by {@code rotation}. */
    Motion rotated(Rotation rotation);

    /** What the server shows besides the displays, at the start and at each keyframe. */
    default void effects(ServerLevel level, BoundingBox box, int blocks) {
    }

    /** A portcullis: straight along {@code offset}, slow at both ends (heavy). */
    record Slide(Vec3 offset, int ticks) implements Motion {
        @Override
        public float ease(float t) {
            return t * t * (3.0F - 2.0F * t);
        }

        @Override
        public Transformation pose(float away) {
            return new Transformation(new Vector3f((float) offset.x, (float) offset.y, (float) offset.z).mul(away), null, null,
                    null);
        }

        @Override
        public Motion rotated(Rotation rotation) {
            return new Slide(turn(offset, rotation), ticks);
        }
    }

    /** A mist barrier: every block shrinks to its middle while mist puffs from the gap. */
    record Dissolve(int ticks) implements Motion {
        /** Never quite 0: a zero scale has no normal matrix. */
        static final float MIN_SCALE = 0.01F;

        @Override
        public float ease(float t) {
            return t;
        }

        @Override
        public Transformation pose(float away) {
            float scale = Math.max(MIN_SCALE, 1.0F - away);
            float shift = (1.0F - scale) / 2.0F;
            return new Transformation(new Vector3f(shift, shift, shift), null, new Vector3f(scale, scale, scale), null);
        }

        @Override
        public Motion rotated(Rotation rotation) {
            return this;
        }

        @Override
        public void effects(ServerLevel level, BoundingBox box, int blocks) {
            Vec3 middle = box.getCenter().getCenter();
            level.sendParticles(ParticleTypes.CLOUD, middle.x, middle.y, middle.z, Math.min(48, blocks * 2),
                    box.getXSpan() * 0.3, box.getYSpan() * 0.3, box.getZSpan() * 0.3, 0.01);
        }
    }

    /** A door that sinks into the floor: slow at first, then faster, until it is gone. */
    record Sink(int depth, int ticks) implements Motion {
        @Override
        public float ease(float t) {
            return t * t;
        }

        @Override
        public Transformation pose(float away) {
            return new Transformation(new Vector3f(0.0F, -depth * away, 0.0F), null, null, null);
        }

        @Override
        public Motion rotated(Rotation rotation) {
            return this;
        }
    }

    /** The motion of an {@code anim} text, or empty if it is malformed. */
    static Optional<Motion> parse(String text) {
        String[] parts = text.trim().split(":");
        try {
            return switch (parts[0]) {
                case "slide" -> {
                    String[] xyz = parts.length == 3 ? parts[1].split(",") : new String[0];
                    if (xyz.length != 3) {
                        yield Optional.empty();
                    }
                    Vec3 offset = new Vec3(Double.parseDouble(xyz[0]), Double.parseDouble(xyz[1]), Double.parseDouble(xyz[2]));
                    yield offset.length() > 0.0 && offset.length() <= MAX_DISTANCE && ticksOk(parts[2])
                            ? Optional.of(new Slide(offset, Integer.parseInt(parts[2]))) : Optional.empty();
                }
                case "dissolve" -> parts.length == 2 && ticksOk(parts[1])
                        ? Optional.of(new Dissolve(Integer.parseInt(parts[1]))) : Optional.empty();
                case "sink" -> {
                    if (parts.length != 3) {
                        yield Optional.empty();
                    }
                    int depth = Integer.parseInt(parts[1]);
                    yield depth >= 1 && depth <= MAX_DISTANCE && ticksOk(parts[2])
                            ? Optional.of(new Sink(depth, Integer.parseInt(parts[2]))) : Optional.empty();
                }
                default -> Optional.empty();
            };
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private static boolean ticksOk(String text) {
        int ticks = Integer.parseInt(text);
        return ticks >= MIN_TICKS && ticks <= MAX_TICKS;
    }

    /**
     * When each keyframe ends, in ticks after the first one starts: at least two, none longer than {@link #FRAME_TICKS}
     * (so far under the 59 ticks a display interpolates at most), the last at {@code ticks}.
     */
    static int[] keyframes(int ticks) {
        int frames = Math.max(2, Mth.positiveCeilDiv(ticks, FRAME_TICKS));
        int[] ends = new int[frames];
        for (int i = 1; i <= frames; i++) {
            ends[i - 1] = Math.round(ticks * i / (float) frames);
        }
        return ends;
    }

    /** As {@code BlockPos.rotate}: a quarter turn clockwise takes (x, z) to (-z, x). */
    private static Vec3 turn(Vec3 v, Rotation rotation) {
        return switch (rotation) {
            case CLOCKWISE_90 -> new Vec3(-v.z, v.y, v.x);
            case CLOCKWISE_180 -> new Vec3(-v.x, v.y, -v.z);
            case COUNTERCLOCKWISE_90 -> new Vec3(v.z, v.y, -v.x);
            case NONE -> v;
        };
    }
}
