package nl.timtoys.corruptedadventure.entity.warden.motion;

import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One chain of bones that swings after the body (MOTION MB-11): cloth strips, chains, a lantern. The client integrates it
 * per frame and adds it on top of the clip.
 *
 * @param bones      from the root out; each further bone lags {@code lagPerBone} more
 * @param stiffness  pull back to the clip's pose, per tick
 * @param damping    0..1, loss per tick
 * @param lagPerBone extra delay per bone in ticks
 * @param yawDrive   how strongly the body's turning swings it
 * @param accelDrive how strongly starting and stopping swing it
 * @param maxDeg     the most it may add to one bone, in degrees
 * @param weightBone a controller bone ({@code position x} 0..1) that fades it, or null for always on
 */
public record SpringChain(List<String> bones, float stiffness, float damping, float lagPerBone,
                          float yawDrive, float accelDrive, float maxDeg, @Nullable String weightBone) {
    public SpringChain {
        bones = List.copyOf(bones);
    }
}
