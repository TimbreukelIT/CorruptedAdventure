package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.GeoBone;

import java.util.List;

/**
 * What the client adds to the clips of one warden, and the state it needs between frames (MOTION MB-9, MB-11): the head
 * follows the look, the spring chains swing, a hit makes it flinch, and a step up is climbed instead of popped. One per
 * warden in {@link WardenPoseCache}: the baked model is shared by all wardens of a kind.
 * <p>
 * Everything is added on top of the bones as the clips left them this frame. GeckoLib sets every bone again before the
 * next frame (a keyed bone to its clip, any other back to its rest) once {@link WardenGeoModel#settle} has cleared the
 * marks our writes leave, so nothing piles up.
 */
final class WardenPose {
    /** Rate of the head's critically damped follow, 1/tick: within 5 % of a new look in about 6 ticks. */
    static final float HEAD_OMEGA = 0.8F;
    /** The head bone's share of the look when the geo has the helper bones {@code look_neck} and {@code look_head}. */
    static final float LOOK_HEAD_SHARE = 0.6F;
    /** Degrees a cloth stays behind per degree/tick the clip turns the bone it hangs from. */
    static final float PARENT_GAIN = 0.8F;
    /** More ticks between two frames than this (out of sight, paused, a lag spike): start again from rest. */
    private static final double MAX_GAP = 5.0;
    /**
     * A render further back in time than this (ticks) is a new warden on a reused id or a jump in time: start again. A
     * render a little behind the last one (a preview drawn at the tick's end, then the world mid-tick) just passes no time.
     */
    private static final double MAX_BACK = 1.0;
    /** Faster than this (blocks/tick) is a teleport the client glides over a few ticks, not a run: it gives no push. */
    private static final double MAX_MOVE = 1.0;
    private static final float DEG = Mth.DEG_TO_RAD;
    private static final float RAD = Mth.RAD_TO_DEG;

    private final WardenRig rig;
    private final CriticalDamper lookYaw = new CriticalDamper(HEAD_OMEGA);
    private final CriticalDamper lookPitch = new CriticalDamper(HEAD_OMEGA);
    private final SpringChainState[] chains;
    private final float[] parentX;
    private final float[] parentZ;
    private double parentTime = Double.NaN;
    private double lastTime = Double.NaN;
    private int lastTick;
    private double velocityX;
    private double velocityZ;
    private boolean hasVelocity;
    private double drawnY = Double.NaN;
    private int lastHurtTime;
    /** Unit vector in the world from the warden to whoever hit it last. */
    private double hitFromX;
    private double hitFromZ = 1.0;
    private long lastSeen;

    WardenPose(WardenRig rig) {
        this.rig = rig;
        List<SpringChain> list = rig.chains();
        this.chains = new SpringChainState[list.size()];
        for (int i = 0; i < chains.length; i++) {
            chains[i] = new SpringChainState(list.get(i));
        }
        this.parentX = new float[chains.length];
        this.parentZ = new float[chains.length];
    }

    WardenRig rig() {
        return rig;
    }

    void seen(long clientTick) {
        lastSeen = clientTick;
    }

    long lastSeen() {
        return lastSeen;
    }

    /**
     * Updates the state to this frame and adds the motion to the bones.
     *
     * @param netHeadYaw the look left or right of the body as GeckoLib passes it (degrees, already in bone sense)
     * @param headPitch  the look up or down as GeckoLib passes it (degrees, negative = down)
     * @param bones      the model's bones as the clips left them this frame
     */
    void frame(SealWarden warden, float partialTick, float netHeadYaw, float headPitch, PoseBones bones) {
        double time = warden.tickCount + partialTick;
        if (Double.isNaN(lastTime) || time - lastTime > MAX_GAP || time < lastTime - MAX_BACK) {
            restart(warden, partialTick, bones);
        }
        float dt = (float) Math.max(0.0, time - lastTime);
        if (warden.tickCount != lastTick) {
            newTick(warden, time, bones);
        }
        boolean fighting = warden.state() == WardenState.ACTIVE && warden.isAlive();

        float lookWeight = fighting && !warden.isStunned()
                ? rig.headWeight() * bones.control(WardenRig.CTRL_HEAD) : 0.0F;
        float yaw = lookYaw.step(Mth.clamp(Mth.wrapDegrees(netHeadYaw), -rig.headYawMax(), rig.headYawMax()) * lookWeight, dt);
        float pitch = lookPitch.step(pitchTarget(headPitch, rig.headPitchMax()) * lookWeight, dt);
        look(bones, yaw, pitch);

        for (int i = 0; i < chains.length; i++) {
            SpringChain chain = rig.chains().get(i);
            float weight = chain.weightBone() == null ? 1.0F : bones.control(chain.weightBone());
            chains[i].step(time, dt, weight);
            swing(chains[i], chain, bones);
        }

        if (warden.hurtTime > lastHurtTime) {
            hitBy(warden);
        }
        lastHurtTime = warden.hurtTime;
        if (fighting) {
            flinch(warden, partialTick, bones);
        }

        double actualY = Mth.lerp(partialTick, warden.yOld, warden.getY());
        drawnY = StepSmoother.follow(drawnY, actualY, dt, warden.onGround());
        lift(bones, (float) (drawnY - actualY));
        lastTime = Math.max(lastTime, time);
    }

    /**
     * Where the head pitches to, degrees as the bone takes it. GeckoLib passes {@code -xRot}, so a target below gives a
     * negative pitch, and a negative x rotation tips the head's front (-z) down. It looks down only: a warden towers over
     * whoever it fights.
     */
    static float pitchTarget(float headPitch, float pitchMax) {
        return Mth.clamp(headPitch, -pitchMax, 0.0F);
    }

    private void restart(SealWarden warden, float partialTick, PoseBones bones) {
        lookYaw.reset(0.0F);
        lookPitch.reset(0.0F);
        for (SpringChainState chain : chains) {
            chain.reset();
        }
        hasVelocity = false;
        parentTime = Double.NaN;
        drawnY = Mth.lerp(partialTick, warden.yOld, warden.getY());
        lastHurtTime = warden.hurtTime;
        lastTick = warden.tickCount - 1;
        lastTime = warden.tickCount + partialTick;
        sampleParents(bones);
    }

    /**
     * Once per new tick: the drive of every chain from how the warden moved in it. A frame that spans more ticks (a low
     * frame rate) gives that drive to each of them, so the delays down the chain stay in ticks.
     */
    private void newTick(SealWarden warden, double time, PoseBones bones) {
        int ticks = Math.clamp(warden.tickCount - lastTick, 1, (int) MAX_GAP + 1);
        lastTick = warden.tickCount;
        double moveX = warden.getX() - warden.xo;
        double moveZ = warden.getZ() - warden.zo;
        // A teleport pushes nothing, and neither does coming to rest after it.
        boolean jumped = moveX * moveX + moveZ * moveZ > MAX_MOVE * MAX_MOVE;
        double accelX = hasVelocity && !jumped ? (moveX - velocityX) / ticks : 0.0;
        double accelZ = hasVelocity && !jumped ? (moveZ - velocityZ) / ticks : 0.0;
        velocityX = moveX;
        velocityZ = moveZ;
        hasVelocity = !jumped;
        float yawRate = Mth.wrapDegrees(warden.yBodyRot - warden.yBodyRotO);
        double[] accel = ModelSpace.toModel(accelX, accelZ, warden.yBodyRot);

        float span = Double.isNaN(parentTime) ? 0.0F : (float) (time - parentTime);
        float[] oldX = parentX.clone();
        float[] oldZ = parentZ.clone();
        sampleParents(bones);
        parentTime = time;
        for (int i = 0; i < chains.length; i++) {
            SpringChain chain = rig.chains().get(i);
            GeoBone root = bones.bone(chain.bones().getFirst());
            if (root == null) {
                continue;
            }
            float rateX = span > 0.05F ? Mth.wrapDegrees(parentX[i] - oldX[i]) / span : 0.0F;
            float rateZ = span > 0.05F ? Mth.wrapDegrees(parentZ[i] - oldZ[i]) / span : 0.0F;
            SpringChainState.Swing drive = SpringChainState.drive(chain, yawRate, (float) accel[0], (float) accel[1],
                    root.getPivotX() / 16.0F, root.getPivotZ() / 16.0F, rateX, rateZ, PARENT_GAIN);
            for (int back = ticks - 1; back >= 0; back--) {
                chains[i].push(warden.tickCount - back, drive);
            }
        }
    }

    /** How far the clip has turned the bones each chain hangs from, summed up the tree (degrees). */
    private void sampleParents(PoseBones bones) {
        for (int i = 0; i < chains.length; i++) {
            GeoBone root = bones.bone(rig.chains().get(i).bones().getFirst());
            float x = 0.0F;
            float z = 0.0F;
            for (GeoBone up = root == null ? null : root.getParent(); up != null; up = up.getParent()) {
                x += up.getRotX() * RAD;
                z += up.getRotZ() * RAD;
            }
            parentX[i] = x;
            parentZ[i] = z;
        }
    }

    private void look(PoseBones bones, float yaw, float pitch) {
        if (yaw == 0.0F && pitch == 0.0F) {
            return;
        }
        GeoBone neck = WardenRig.LOOK_HEAD.equals(rig.head()) ? bones.bone(WardenRig.LOOK_NECK) : null;
        float headShare = neck == null ? 1.0F : LOOK_HEAD_SHARE;
        turn(bones.bone(rig.head()), pitch * headShare, yaw * headShare);
        turn(neck, pitch * (1.0F - headShare), yaw * (1.0F - headShare));
    }

    private static void turn(@Nullable GeoBone bone, float pitch, float yaw) {
        if (bone != null) {
            bone.setRotX(bone.getRotX() + pitch * DEG);
            bone.setRotY(bone.getRotY() + yaw * DEG);
        }
    }

    private static void swing(SpringChainState state, SpringChain chain, PoseBones bones) {
        for (int i = 0; i < state.size(); i++) {
            GeoBone bone = bones.bone(chain.bones().get(i));
            if (bone != null) {
                bone.setRotX(bone.getRotX() + state.relativeX(i) * DEG);
                bone.setRotZ(bone.getRotZ() + state.relativeZ(i) * DEG);
            }
        }
    }

    /** A new hit: it flinches away from the nearest player (the client does not know who hit; in a fight it is them). */
    private void hitBy(SealWarden warden) {
        Player near = warden.level().getNearestPlayer(warden, 16.0);
        double dx = near == null ? 0.0 : near.getX() - warden.getX();
        double dz = near == null ? 0.0 : near.getZ() - warden.getZ();
        double length = Math.sqrt(dx * dx + dz * dz);
        if (length < 1.0E-3) {
            // Nobody near: as if hit from the front.
            float yaw = warden.yBodyRot * DEG;
            hitFromX = -Mth.sin(yaw);
            hitFromZ = Mth.cos(yaw);
        } else {
            hitFromX = dx / length;
            hitFromZ = dz / length;
        }
    }

    private void flinch(SealWarden warden, float partialTick, PoseBones bones) {
        float amount = Flinch.envelope(warden.hurtTime, warden.hurtDuration, partialTick);
        if (amount <= 0.0F || rig.flinchBones().isEmpty()) {
            return;
        }
        double[] toward = ModelSpace.toModel(hitFromX, hitFromZ, warden.yBodyRot);
        for (int i = 0; i < rig.flinchBones().size(); i++) {
            GeoBone bone = bones.bone(rig.flinchBones().get(i));
            if (bone != null) {
                float[] lean = Flinch.lean((float) toward[0], (float) toward[1],
                        amount * Flinch.DEGREES * (i == 0 ? 1.0F : Flinch.FOLLOW));
                bone.setRotX(bone.getRotX() + lean[0] * DEG);
                bone.setRotZ(bone.getRotZ() + lean[1] * DEG);
            }
        }
    }

    /** Moves the whole model up or down by {@code blocks} (its top bones; GeckoLib's position y is plain up). */
    private static void lift(PoseBones bones, float blocks) {
        if (Math.abs(blocks) < 1.0E-4F) {
            return;
        }
        for (GeoBone root : bones.roots()) {
            root.setPosY(root.getPosY() + blocks * 16.0F);
        }
    }
}
