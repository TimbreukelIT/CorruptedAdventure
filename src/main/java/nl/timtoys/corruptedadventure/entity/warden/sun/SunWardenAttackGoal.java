package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/** Picks the next attack after a pause and plays it out; a stun or phase change stops it. */
final class SunWardenAttackGoal extends Goal {
    private final SunWarden warden;
    private SunAttack attack;
    private int ticks;
    private int pause = 30;
    private int stormWait;

    SunWardenAttackGoal(SunWarden warden) {
        this.warden = warden;
        // Not MOVE or LOOK: the stride goal keeps those, this one holds the warden still itself while it strikes.
        setFlags(EnumSet.noneOf(Flag.class));
    }

    @Override
    public boolean canUse() {
        if (!warden.mayAttack() || warden.getTarget() == null) {
            return false;
        }
        if (stormWait > 0) {
            stormWait--;
        }
        return --pause <= 0;
    }

    @Override
    public boolean canContinueToUse() {
        return warden.mayAttack() && attack != null && ticks < attack.length;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        attack = pick(warden.getTarget());
        ticks = 0;
        warden.beginAttack(attack, warden.getTarget());
    }

    @Override
    public void tick() {
        ticks++;
        LivingEntity target = warden.getTarget();
        warden.getNavigation().stop();
        warden.setZza(0.0F);
        // It follows its prey until just before the blow, then commits.
        if (target != null && ticks < attack.hit - 5) {
            warden.faceTowards(target.position(), 8.0F);
        }
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().tick(level, attack, ticks);
        }
    }

    @Override
    public void stop() {
        if (attack != null) {
            if (ticks < attack.length) {
                warden.stopTriggeredAnim(SunWardenAnimations.ACTION, attack.animation);
            }
            warden.endAttack();
        }
        attack = null;
        int base = SunWardenConfig.ATTACK_PAUSE.get();
        pause = warden.phase() >= 3 ? base * 2 / 3 : base;
    }

    private SunAttack pick(LivingEntity target) {
        if (warden.phase() >= 2 && stormWait <= 0) {
            stormWait = SunWardenConfig.STORM_CALL_COOLDOWN.get();
            return SunAttack.STORM_CALL;
        }
        Vec3 to = target.position().subtract(warden.position());
        boolean near = to.x * to.x + to.z * to.z <= Math.pow(SunWardenConfig.SWEEP_REACH.get(), 2);
        int sweep = near ? 5 : 0;
        int throwing = near ? 2 : 5;
        int spikes = 3;
        int roll = warden.getRandom().nextInt(sweep + throwing + spikes);
        if (roll < sweep) {
            return SunAttack.SWEEP;
        }
        return roll < sweep + throwing ? SunAttack.THROW : SunAttack.SPIKES;
    }
}
