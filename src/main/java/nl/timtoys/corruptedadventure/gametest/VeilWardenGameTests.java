package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

/**
 * The Veil Warden in its real cloister, built high above the test area: its blows land, in phase 2 it is only solid in a
 * pedestal's light, phase 3 drops the middle strip and opens the core, and giving up puts the floor back.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class VeilWardenGameTests {
    private static final int HEIGHT = 80;

    private VeilWardenGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = "veil_warden", timeoutTicks = 6000)
    public static void theFightRunsThroughItsThreePhasesAndTheCourtyardComesBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        TempleDesign temple = WardenKind.VEIL.temple();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
        temple.build(new TempleCanvas(level, site, temple.layout(), site.world(temple.layout().protect().get(0)),
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState()));
        WardenArena arena = WardenArenas.of(level).add(level, "gametest_veil", WardenKind.VEIL, site);
        for (int i = 0; i < 4; i++) {
            helper.assertTrue(level.getBlockState(arena.pedestal(i)).getBlock() instanceof SealPedestalBlock, "pedestal " + i);
        }
        BlockPos strip = site.world(0, -1, 5);
        BlockPos plinth = site.world(0, -1, 0);
        int[] broken = VeilCloisterLayout.BREAKING_PILLARS[0];
        BlockPos pillar = site.world(broken[0], 2, broken[1]);
        helper.assertTrue(level.getBlockState(pillar).is(Blocks.QUARTZ_PILLAR), "the pillar stands");

        // The courtyard is far wider than what a test keeps ticking: without this the warden freezes at the edge.
        force(level, site, true);
        ServerPlayer player = GameTestPlayers.survival(helper);
        player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000.0);
        player.setHealth(1000.0F);
        Vec3 start = site.world(new Vec3(0.0, 0.0, 6.0));
        player.teleportTo(start.x, start.y, start.z);
        TheVeilWarden[] awake = new TheVeilWarden[1];
        helper.startSequence()
                // The test server runs ahead of chunk loading: a warden that walks into a chunk that does not tick yet freezes.
                .thenWaitUntil(() -> helper.assertTrue(ticking(level, site), "the court ticks"))
                .thenExecute(() -> {
                    helper.assertTrue(arena.wake(level, false), "wakes");
                    awake[0] = (TheVeilWarden) arena.warden(level);
                })
                .thenWaitUntil(() -> helper.assertTrue(awake[0].state() == WardenState.ACTIVE, "active"))
                .thenWaitUntil(() -> helper.assertTrue(player.getHealth() < 1000.0F, "a blow lands"))
                .thenExecute(() -> awake[0].setHealth(awake[0].getMaxHealth() * 0.5F))
                .thenExecuteAfter(2, () -> helper.assertValueEqual(awake[0].phase(), 2, "phase"))
                // Waiting on the warden itself: forced chunks do not tick it from the first game tick on.
                .thenWaitUntil(() -> helper.assertFalse(awake[0].isChangingPhase(), "phase 2 settles"))
                .thenExecute(() -> {
                    awake[0].stun(40);
                    awake[0].setVeiled(false);
                    helper.assertFalse(hit(level, player, awake[0], site, 0.0, 16.0), "only mist outside the light");
                    helper.assertTrue(hit(level, player, awake[0], site, VeilCloisterLayout.PEDESTAL,
                            VeilCloisterLayout.PEDESTAL - 3), "solid in a pedestal's light");
                    awake[0].setHealth(awake[0].getMaxHealth() * 0.25F);
                })
                .thenWaitUntil(() -> helper.assertTrue(awake[0].phase() == 3, "phase 3"))
                .thenWaitUntil(() -> {
                    helper.assertTrue(level.getBlockState(strip).isAir(), "the strip fell");
                    helper.assertTrue(level.getBlockState(pillar).isAir(), "the pillar broke");
                    helper.assertFalse(awake[0].isChangingPhase(), "phase 3 settles");
                })
                .thenExecute(() -> {
                    helper.assertFalse(level.getBlockState(plinth).isAir(), "the plinth stays");
                    awake[0].stun(40);
                    awake[0].invulnerableTime = 0;
                    float before = awake[0].getHealth();
                    helper.assertTrue(awake[0].getParts()[0].hurt(level.damageSources().playerAttack(player), 10.0F), "core");
                    float core = before - awake[0].getHealth();
                    awake[0].invulnerableTime = 0;
                    before = awake[0].getHealth();
                    awake[0].hurt(level.damageSources().playerAttack(player), 10.0F);
                    helper.assertTrue(core > (before - awake[0].getHealth()) * 1.5F, "the core takes double");
                    player.kill();
                })
                .thenWaitUntil(() -> helper.assertTrue(arena.isIdle() && !arena.isRestoring(), "given up and restored"))
                .thenExecuteAfter(5, () -> {
                    helper.assertFalse(level.getBlockState(strip).isAir(), "floor back");
                    helper.assertTrue(level.getBlockState(pillar).is(Blocks.QUARTZ_PILLAR), "pillar back");
                    helper.assertValueEqual(awake[0].state(), WardenState.SLEEPING, "asleep");
                    WardenArenas.of(level).remove(level, arena.id());
                    awake[0].discard();
                    GameTestPlayers.remove(helper, player);
                    force(level, site, false);
                })
                .thenSucceed();
    }

    private static boolean ticking(ServerLevel level, WardenSite site) {
        for (int x = -VeilCloisterLayout.COURT; x <= VeilCloisterLayout.COURT; x += 8) {
            for (int z = -VeilCloisterLayout.COURT; z <= VeilCloisterLayout.COURT; z += 8) {
                if (!level.isPositionEntityTicking(site.world(x, 0, z))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void force(ServerLevel level, WardenSite site, boolean forced) {
        ChunkPos centre = new ChunkPos(site.origin());
        if (forced) {
            // Load the ring round them now: a chunk only ticks entities once its neighbours are there.
            for (int x = -4; x <= 4; x++) {
                for (int z = -4; z <= 4; z++) {
                    level.getChunk(centre.x + x, centre.z + z);
                }
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                level.setChunkForced(centre.x + x, centre.z + z, forced);
            }
        }
    }

    private static boolean hit(ServerLevel level, ServerPlayer player, TheVeilWarden warden, WardenSite site,
                               double x, double z) {
        Vec3 at = site.world(new Vec3(x, 0.0, z));
        warden.setPos(at.x, at.y, at.z);
        warden.invulnerableTime = 0;
        return warden.hurt(level.damageSources().playerAttack(player), 4.0F);
    }
}
