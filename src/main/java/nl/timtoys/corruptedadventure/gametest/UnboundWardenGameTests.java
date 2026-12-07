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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundPitRules;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWarden;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitShape;

/**
 * The Unbound Warden in the arena of The Chained Pit (the platforms and the drawbridge only; no rim or pit), high above
 * the test area: the drawbridge going up, the pedestal's light, the low gravity of phase 2, a fall into the mist, the
 * sinking and the falling platforms of phase 3. Own batch: the arena is far wider than the space between tests.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class UnboundWardenGameTests {
    private static final int HEIGHT = 60;

    private UnboundWardenGameTests() {
    }

    @GameTest(template = "gametest/empty", batch = "unbound_warden", timeoutTicks = 900)
    public static void theFightTakesTheArenaApartAndPutsItBack(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
        forceChunks(level, site, true);
        buildArena(level, site);
        WardenArena arena = WardenArenas.of(level).add(level, "gametest_unbound", WardenKind.UNBOUND, site);
        ServerPlayer player = player(helper, site, 0.5, 14.0);
        ServerPlayer faller = player(helper, site, 4.0, 0.5);
        BlockPos bridge = site.world(0, ChainedPitLayout.drawbridgeHeight(ChainedPitLayout.GATE_Z - 5) - 1, ChainedPitLayout.GATE_Z - 5);
        BlockPos between = site.world(ChainedPitLayout.BETWEEN_OFFSET, -1, -ChainedPitLayout.BETWEEN_OFFSET);
        BlockPos northSocket = site.world(2, -1, -ChainedPitLayout.SOCKET_DISTANCE);
        helper.assertTrue(arena.wake(level, false), "wakes");
        SealWarden warden = arena.warden(level);
        helper.assertTrue(warden instanceof UnboundWarden, "the kind's own warden");
        UnboundWarden unbound = (UnboundWarden) warden;
        // Its attacks would kill the test's players: it is stunned from the moment it could attack.
        helper.startSequence()
                // The chunk may take a few ticks before its entities tick.
                .thenWaitUntil(() -> helper.assertValueEqual(unbound.state(), WardenState.ACTIVE, "state"))
                .thenExecute(() -> {
                    unbound.stun(10000);
                    helper.assertTrue(level.getBlockState(bridge).isAir() && level.getBlockState(site.world(0, ChainedPitLayout.RIM_Y - 1, ChainedPitLayout.GATE_Z - 1)).isAir(),
                            "drawbridge pulled up");
                })
                .thenExecuteAfter(2, () -> {
                    int beam = unbound.beam();
                    helper.assertTrue(beam >= 0, "one pedestal lights him");
                    Vec3 lit = Vec3.atBottomCenterOf(arena.pedestal(beam));
                    helper.assertTrue(unbound.inBeam(lit), "by the lit pedestal");
                    Vec3 opposite = unbound.position().subtract(lit.subtract(unbound.position()));
                    helper.assertFalse(unbound.inBeam(opposite), "not on the far side");
                    unbound.setHealth(unbound.getMaxHealth() * 0.5F);
                })
                .thenExecuteAfter(5, () -> {
                    helper.assertValueEqual(unbound.phase(), 2, "phase 2");
                    helper.assertTrue(player.getAttributeValue(Attributes.GRAVITY) < 0.08, "lighter");
                    Vec3 down = site.world(new Vec3(9.0, -9.0, 4.0));
                    faller.teleportTo(down.x, down.y, down.z);
                    UnboundPitRules.apply(faller);
                    helper.assertValueEqual(arena.fate(faller.getUUID()), WardenArena.Fate.EJECTED, "thrown out");
                    helper.assertTrue(faller.position().distanceTo(arena.exit()) < 1.0, "on the forecourt");
                    helper.assertValueEqual(faller.getAttributeValue(Attributes.GRAVITY), 0.08, "own weight again");
                })
                // The first small platform: 3 s of warning after one interval.
                .thenWaitUntil(() -> helper.assertTrue(level.getBlockState(between).isAir(), "a small platform breaks"))
                .thenExecuteAfter(1, () -> unbound.setHealth(unbound.getMaxHealth() * 0.2F))
                .thenWaitUntil(() -> helper.assertTrue(level.getBlockState(northSocket).isAir(), "a socket platform falls"))
                .thenExecuteAfter(1, () -> {
                    helper.assertValueEqual(unbound.phase(), 3, "phase 3");
                    helper.assertTrue(unbound.getY() < site.origin().getY() - 4.0, "he hangs in the pit");
                    helper.assertTrue(unbound.getZ() < site.origin().getZ() - 8.0, "over the north edge");
                    arena.reset(level);
                })
                .thenWaitUntil(() -> helper.assertFalse(arena.isRestoring(), "restore done"))
                .thenExecuteAfter(5, () -> {
                    helper.assertTrue(!level.getBlockState(between).isAir() && !level.getBlockState(northSocket).isAir()
                            && !level.getBlockState(bridge).isAir(), "restored");
                    helper.assertValueEqual(unbound.state(), WardenState.SLEEPING, "asleep");
                    helper.assertValueEqual(player.getAttributeValue(Attributes.GRAVITY), 0.08, "own weight again");
                    WardenArenas.of(level).remove(level, arena.id());
                    unbound.discard();
                    clearArena(level, site);
                    forceChunks(level, site, false);
                    GameTestPlayers.remove(helper, faller);
                    GameTestPlayers.remove(helper, player);
                })
                .thenSucceed();
    }

    /** He walks and sinks into neighbouring chunks, which the test itself does not keep ticking. */
    private static void forceChunks(ServerLevel level, WardenSite site, boolean forced) {
        ChunkPos middle = new ChunkPos(site.origin());
        for (int x = -3; x <= 3; x++) {
            for (int z = -3; z <= 3; z++) {
                level.setChunkForced(middle.x + x, middle.z + z, forced);
            }
        }
    }

    private static ServerPlayer player(GameTestHelper helper, WardenSite site, double x, double z) {
        ServerPlayer player = GameTestPlayers.survival(helper);
        Vec3 at = site.world(new Vec3(x, 0.0, z));
        player.teleportTo(at.x, at.y, at.z);
        return player;
    }

    private static void buildArena(ServerLevel level, WardenSite site) {
        forArena((x, y, z) -> {
            BlockState state = ChainedPitShape.stateAt(x, y, z);
            if (state != null && !state.isAir()) {
                level.setBlock(site.world(x, y, z), state, 18);
            }
        });
        for (int[] socket : ChainedPitLayout.SOCKETS) {
            level.setBlock(site.world(socket[0], 0, socket[1]), ModWardens.SEAL_PEDESTAL.get().defaultBlockState(), 18);
        }
    }

    private static void clearArena(ServerLevel level, WardenSite site) {
        forArena((x, y, z) -> level.setBlock(site.world(x, y, z), Blocks.AIR.defaultBlockState(), 18));
    }

    private interface Cell {
        void accept(int x, int y, int z);
    }

    private static void forArena(Cell cell) {
        int reach = (int) Math.ceil(ChainedPitLayout.ARENA_RADIUS);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z < ChainedPitLayout.GATE_Z; z++) {
                for (int y = ChainedPitLayout.PLATFORM_BOTTOM; y <= ChainedPitLayout.RIM_Y + 1; y++) {
                    if (ChainedPitLayout.partAt(x, y, z) != ChainedPitLayout.Part.NONE) {
                        cell.accept(x, y, z);
                    }
                }
            }
        }
    }
}
