package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.jetbrains.annotations.Nullable;

/**
 * Phase 2, it becomes the mist: it dissolves, is gone for a while, takes its place beside its prey unseen (the lantern's
 * glow and a column of mist give it away for {@link VeilWardenMotion#APPEAR_LEAD} ticks) and strikes out of the mist.
 * The strike opens a string on the attack runner; then it lingers ({@code lingerTicks}) and dissolves again. Server.
 */
final class VeilMist {
    /** It comes out of the mist this far from its prey; the strike's lunge brings the blade onto them. */
    static final double APPEARS_AT = 5.0;
    /** Turning while unseen before it comes out: a ghost turns at once. */
    private static final float GHOST_TURN = 30.0F;
    /** Its middle keeps this far from a pedestal's along x or z (boxes): half its width and half the pedestal block. */
    static final double PEDESTAL_CLEAR = 1.25 + 0.5;
    /** Where the straight way would put it in a pedestal, it comes out this far round its prey instead. */
    private static final double SIDESTEP_RAD = Math.toRadians(35.0);

    private final TheVeilWarden warden;
    /** Counts its strikes, so it comes from another side each time. */
    private int turn;
    @Nullable
    private Vec3 appearAt;
    /** The hidden tick it took its place: the strike comes no sooner than its full warning after that. */
    private int appearFrom;

    VeilMist(TheVeilWarden warden) {
        this.warden = warden;
    }

    /** Whether it is dissolving or gone (the fight goal waits). */
    boolean busy() {
        VeilAction action = warden.action();
        return action == VeilAction.DISSOLVE || action == VeilAction.HIDDEN;
    }

    /** It starts to dissolve where it stands. */
    void dissolve(ServerLevel level) {
        if (warden.getMoveControl() instanceof WardenMoveControl move) {
            move.brake();
        }
        warden.getNavigation().stop();
        appearAt = null;
        warden.setAction(VeilAction.DISSOLVE);
        warden.triggerAnim(WardenControllers.BODY, VeilWardenMotion.DISSOLVE_CLIP);
        VeilEffects.sound(level, warden.position().add(0.0, 5.0, 0.0), VeilEffects.Cue.DISSOLVE);
    }

    void tick(ServerLevel level, @Nullable LivingEntity target) {
        VeilAction action = warden.action();
        int ticks = warden.actionTicks();
        if (action == VeilAction.DISSOLVE && ticks >= VeilWardenMotion.DISSOLVE_TICKS) {
            warden.setVeiled(true);
            VeilEffects.vanished(level, warden);
            warden.setAction(VeilAction.HIDDEN);
        } else if (action == VeilAction.HIDDEN) {
            hidden(level, target, ticks);
        }
    }

    /** Gone: near the end it takes its place beside the prey, turns to it unseen, and strikes. */
    private void hidden(ServerLevel level, @Nullable LivingEntity target, int ticks) {
        int hidden = ServerConfig.VEIL_WARDEN.hiddenTicks.get();
        if (target == null || ticks < hidden - VeilWardenMotion.APPEAR_LEAD) {
            return;
        }
        if (appearAt == null) {
            appearAt = appearSpot(target.position());
            appearFrom = ticks;
            // Unseen, and the client's three-tick glide is over long before it shows.
            warden.setPos(appearAt.x, appearAt.y, appearAt.z);
            VeilEffects.sound(level, appearAt, VeilEffects.Cue.APPEAR);
        }
        warden.turnToward(target.getX(), target.getZ(), GHOST_TURN);
        if (ticks % 2 == 0) {
            VeilEffects.mistColumn(level, appearAt,
                    Math.min(1.0, (ticks - appearFrom) / (double) VeilWardenMotion.APPEAR_LEAD));
        }
        // Without a prey around its warning (none in reach for a while) it waits out the whole warning all the same.
        if (ticks >= hidden && ticks - appearFrom >= VeilWardenMotion.APPEAR_LEAD) {
            warden.setVeiled(false);
            appearAt = null;
            turn++;
            if (!warden.strike(VeilAttack.STRIKE, target)) {
                // No strike: solid where it stands, and the dissolve's held pose let go.
                reset();
            }
        }
    }

    /** Back to solid where it stands (stun, phase change, sleep). */
    void reset() {
        if (busy()) {
            warden.stopTriggeredAnim(WardenControllers.BODY, VeilWardenMotion.DISSOLVE_CLIP);
            warden.setAction(VeilAction.NONE);
        }
        warden.setVeiled(false);
        appearAt = null;
    }

    /**
     * Where it comes out of the mist: beside the prey, from a different side each time. Prey standing in a pedestal's
     * light draws it into that light, where it can be hit.
     */
    Vec3 appearSpot(Vec3 prey) {
        WardenSite site = warden.site();
        Vec3 local = site.local(prey);
        int p = VeilCloisterLayout.PEDESTAL;
        Vec3 pedestal = new Vec3(Math.copySign(p, local.x), 0.0, Math.copySign(p, local.z));
        Vec3 from;
        if (VeilStrikes.near(local, pedestal, ServerConfig.VEIL_WARDEN.sightCircleRadius.get())) {
            from = flat(pedestal.subtract(local));
        } else {
            double angle = turn * 2.4;
            from = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
        }
        if (from.lengthSqr() < 0.25) {
            from = flat(local.scale(-1.0));
        }
        if (from.lengthSqr() < 0.25) {
            from = new Vec3(1.0, 0.0, 0.0);
        }
        Vec3 spot = clearOfPedestals(local, from.normalize());
        return site.world(TheVeilWarden.onFloor(spot.x, spot.z));
    }

    /**
     * {@link #APPEARS_AT} from its prey along {@code dir} (local); where its box would stand in a pedestal, a little round
     * its prey to the side that clears it most. The two sides lie 5.7 apart, at least 4.0 along x or z, so one of them
     * keeps {@link #PEDESTAL_CLEAR}.
     */
    static Vec3 clearOfPedestals(Vec3 prey, Vec3 dir) {
        Vec3 spot = prey.add(dir.scale(APPEARS_AT));
        int p = VeilCloisterLayout.PEDESTAL;
        Vec3 pedestal = new Vec3(Math.copySign(p, spot.x), 0.0, Math.copySign(p, spot.z));
        if (pedestalGap(spot, pedestal) >= PEDESTAL_CLEAR) {
            return spot;
        }
        Vec3 left = prey.add(dir.yRot((float) SIDESTEP_RAD).scale(APPEARS_AT));
        Vec3 right = prey.add(dir.yRot((float) -SIDESTEP_RAD).scale(APPEARS_AT));
        return pedestalGap(left, pedestal) >= pedestalGap(right, pedestal) ? left : right;
    }

    /** How far its middle stands from a pedestal's along x or z, whichever is more (its box clears at {@link #PEDESTAL_CLEAR}). */
    static double pedestalGap(Vec3 spot, Vec3 pedestal) {
        return Math.max(Math.abs(spot.x - pedestal.x), Math.abs(spot.z - pedestal.z));
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0.0, v.z);
    }
}
