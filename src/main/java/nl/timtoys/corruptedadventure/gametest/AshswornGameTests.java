package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornWarden;
import nl.timtoys.corruptedadventure.registry.ModAshsworn;

/**
 * The Ashsworn: a summoned one is a statue nothing hurts; woken, a hit from in front counts for more than one from
 * behind while its seal heart is open. The arena changes need a built temple (teststop). In the empty 9 × 7 × 9
 * {@code gametest/hollow_arena}.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AshswornGameTests {
    private static final BlockPos MIDDLE = new BlockPos(4, 2, 4);

    private AshswornGameTests() {
    }

    @GameTest(template = "gametest/hollow_arena", timeoutTicks = 160)
    public static void theSealHeartTakesMoreFromInFrontOnceWoken(GameTestHelper helper) {
        AshswornWarden warden = helper.spawn(ModAshsworn.ASHSWORN.get(), MIDDLE);
        ServerPlayer player = GameTestPlayers.survival(helper);
        float full = warden.getHealth();
        warden.hurt(helper.getLevel().damageSources().playerAttack(player), 20.0F);
        helper.assertTrue(warden.state() == WardenState.SLEEPING && warden.getHealth() == full, "a statue takes nothing");
        warden.awaken();
        helper.runAfterDelay(warden.wakeTicks() + 5, () -> {
            helper.assertTrue(warden.state() == WardenState.ACTIVE, "awake");
            warden.setYRot(0.0F);
            warden.yBodyRot = 0.0F;
            warden.openSeal(100);
            // Yaw 0 looks to +z.
            float front = hit(helper, warden, player, new Vec3(0.0, 0.0, 3.0));
            float back = hit(helper, warden, player, new Vec3(0.0, 0.0, -3.0));
            helper.assertTrue(back > 0.0F && front > back * 1.5F, "front " + front + " against back " + back);
            GameTestPlayers.remove(helper, player);
            warden.discard();
            helper.succeed();
        });
    }

    private static float hit(GameTestHelper helper, AshswornWarden warden, ServerPlayer player, Vec3 offset) {
        player.moveTo(warden.position().add(offset));
        warden.invulnerableTime = 0;
        float before = warden.getHealth();
        warden.hurt(helper.getLevel().damageSources().playerAttack(player), 20.0F);
        return before - warden.getHealth();
    }
}
