package nl.timtoys.corruptedadventure.entity.warden;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

import java.util.EnumSet;

/**
 * The warden's target: the nearest of its fighters, in sight or not (mist and ash never hide anyone from it), looked at
 * again every few seconds with a margin against flickering between two.
 */
public class WardenTargetGoal extends Goal {
    private static final int RETARGET_TICKS = 40;

    private final SealWarden warden;

    public WardenTargetGoal(SealWarden warden) {
        this.warden = warden;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        return warden.state() == WardenState.ACTIVE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity current = warden.getTarget();
        boolean valid = current != null && warden.isPrey(current);
        if (valid && warden.tickCount % RETARGET_TICKS != 0) {
            return;
        }
        LivingEntity best = valid ? current : null;
        double bestDistance = valid ? current.distanceToSqr(warden) * 0.6 : Double.MAX_VALUE;
        for (ServerPlayer player : warden.fighters()) {
            double distance = player.distanceToSqr(warden);
            if (warden.isPrey(player) && distance < bestDistance) {
                best = player;
                bestDistance = distance;
            }
        }
        warden.setTarget(best);
    }

    @Override
    public void stop() {
        warden.setTarget(null);
    }
}
