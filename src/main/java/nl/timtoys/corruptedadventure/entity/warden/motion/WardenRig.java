package nl.timtoys.corruptedadventure.entity.warden.motion;

import java.util.List;

/**
 * What the client moves on top of the clips of one warden (MOTION MB-9, MB-11): head tracking, spring chains and the
 * bones of the flinch. Plain data, so a warden's renderer fills it and the common tests can check its bone names
 * against the geo. Angles in degrees.
 *
 * @param head         the bone the head tracking turns: {@link #LOOK_HEAD} once the geo has it, else the keyed head
 * @param headYawMax   how far the head turns left or right of the body
 * @param headPitchMax how far the head bows down (it never looks up past level)
 * @param headWeight   0..1, how much of the look it follows (0.5 for a stately one); a {@link #CTRL_HEAD} bone in
 *                     the clip scales it, and it is 0 during an attack's lock
 * @param chains       spring chains (cloth, chains, lantern)
 * @param flinchBones  bones that lean away from a hit (additive, it never breaks off an attack)
 */
public record WardenRig(String head, float headYawMax, float headPitchMax, float headWeight,
                        List<SpringChain> chains, List<String> flinchBones) {
    /** Empty helper bones above the head, never keyed, that take the head tracking (40 / 60 %). */
    public static final String LOOK_NECK = "look_neck";
    public static final String LOOK_HEAD = "look_head";
    /** Controller bones: their {@code position x} (0..1) in a clip is a weight, not a movement. */
    public static final String CTRL_HEAD = "ctrl_head";
    public static final String CTRL_CLOTH = "ctrl_cloth";

    public WardenRig {
        chains = List.copyOf(chains);
        flinchBones = List.copyOf(flinchBones);
    }

    /** Only head tracking, no springs or flinch. */
    public static WardenRig headOnly(String head, float yawMax, float pitchMax, float weight) {
        return new WardenRig(head, yawMax, pitchMax, weight, List.of(), List.of());
    }
}
