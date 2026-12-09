package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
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
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.unbound.SwordArc;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundAttack;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundPitRules;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWarden;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWardenMotion;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitShape;

import java.util.List;
import java.util.function.IntPredicate;

/**
 * The Unbound Warden in the arena of The Chained Pit (the platforms and the drawbridge only; no rim or pit), high above
 * the test area: the drawbridge going up, the pedestal's light, the low gravity of phase 2, a fall into the mist, the
 * sinking and the falling platforms of phase 3; and his attacks on the runner (MOTION §3 M4): the sword arc's sectors, the
 * string of phase 2 and the slam's cone in phase 3. Own batches: the arena is far wider than the space between tests.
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

    /** The sword arc's damage follows the blade: its right side is hit on the first damage tick, its left on the last. */
    @GameTest(template = "gametest/empty", batch = "motion_unbound", timeoutTicks = 1200)
    public static void theSweepHitsWhereTheBladePasses(GameTestHelper helper) {
        Pit pit = Pit.create(helper, "motion_unbound");
        List<SwordArc> arcs = UnboundWardenMotion.SWEEP_ARCS;
        // His prey stands straight ahead beyond the blade, so he does not turn; one fighter in the middle of each sector.
        ServerPlayer prey = pit.player();
        prey.setInvulnerable(true);
        ServerPlayer[] fighters = new ServerPlayer[arcs.size()];
        for (int i = 0; i < fighters.length; i++) {
            fighters[i] = pit.player();
        }
        UnboundWarden warden = pit.wake();
        warden.setNoAi(true);
        float full = fighters[0].getMaxHealth();
        WardenAttackSpec spec = UnboundWardenMotion.SWEEP;
        pit.fight(warden, () -> {
            pit.around(warden, prey, 0.0F, UnboundWardenMotion.SWEEP_REACH + 3.0);
            for (int i = 0; i < fighters.length; i++) {
                float angle = middle(arcs.get(i));
                pit.around(warden, fighters[i], angle, reach(arcs.get(i), angle));
            }
            helper.assertTrue(warden.strike(UnboundAttack.SWEEP, prey), "the sweep starts");
        }, t -> {
            if (t >= 0 && t < spec.activeStart()) {
                for (ServerPlayer fighter : fighters) {
                    helper.assertTrue(fighter.getHealth() == full, "no hit before " + spec.activeStart() + ", hit on " + t);
                }
            } else if (t >= spec.activeStart() && t <= spec.activeEnd()) {
                int sector = t - spec.activeStart();
                for (int i = 0; i < fighters.length; i++) {
                    boolean hit = fighters[i].getHealth() < full;
                    helper.assertTrue(hit == i <= sector, "sector " + i + (hit ? " hit" : " not hit") + " on " + t);
                }
            } else if (t < 0) {
                ServerPlayer[] all = java.util.Arrays.copyOf(fighters, fighters.length + 1);
                all[fighters.length] = prey;
                pit.done(all);
                return true;
            }
            return false;
        });
    }

    /** Unbound, the sword arc opens a string: the chain follows on the tick the arc ends, without a pause. */
    @GameTest(template = "gametest/empty", batch = "motion_unbound_string", timeoutTicks = 1500)
    public static void unboundTheSweepHandsOverToTheChain(GameTestHelper helper) {
        Pit pit = Pit.create(helper, "motion_unbound_string");
        ServerPlayer player = pit.player();
        player.setInvulnerable(true);
        UnboundWarden warden = pit.wake();
        warden.setNoAi(true);
        long[] started = {-1L};
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(warden.state(), WardenState.ACTIVE, "state"))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.5F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 2 && warden.mayStrike(), "phase 2"))
                .thenExecute(() -> {
                    pit.around(warden, player, 0.0F, 7.0);
                    warden.setTarget(player);
                    helper.assertTrue(warden.strike(UnboundAttack.SWEEP, player), "the string starts");
                    helper.assertTrue(warden.attackRunner().current() == UnboundWardenMotion.SWEEP_DRIFT, "the drifting arc");
                    started[0] = helper.getTick();
                })
                .thenWaitUntil(() -> helper.assertTrue(
                        warden.attackRunner().current() == UnboundWardenMotion.CHAIN_DRIFT, "the chain"))
                .thenExecute(() -> {
                    helper.assertValueEqual(helper.getTick() - started[0], (long) UnboundWardenMotion.SWEEP_DRIFT.recoveryEnd(),
                            "ticks to the chain");
                    helper.assertValueEqual(warden.attackRunner().ticks(), 0, "the chain's first tick");
                })
                .thenWaitUntil(() -> helper.assertFalse(warden.attackRunner().isRunning(), "the string ends"))
                .thenExecute(() -> pit.done(player))
                .thenSucceed();
    }

    /** Hanging in the pit he turns inside his cone only, and the slam's mark stays in it and near his sword. */
    @GameTest(template = "gametest/empty", batch = "motion_unbound_slam", timeoutTicks = 2000)
    public static void inThePitTheSlamStaysInItsCone(GameTestHelper helper) {
        Pit pit = Pit.create(helper, "motion_unbound_slam");
        ServerPlayer player = pit.player();
        player.setInvulnerable(true);
        UnboundWarden warden = pit.wake();
        warden.setNoAi(true);
        float facing = pit.arena().site().facing().toYRot();
        float cone = UnboundWarden.SUNK_CONE_DEG + 0.5F;
        helper.startSequence()
                .thenWaitUntil(() -> helper.assertValueEqual(warden.state(), WardenState.ACTIVE, "state"))
                .thenExecute(() -> warden.setHealth(warden.getMaxHealth() * 0.2F))
                .thenWaitUntil(() -> helper.assertTrue(warden.phase() == 3 && warden.mayStrike(), "hanging in the pit"))
                .thenExecute(() -> {
                    helper.assertTrue(Math.abs(Mth.wrapDegrees(warden.getYRot() - facing)) <= cone, "facing the middle");
                    // Far outside his cone, on the platform's height.
                    float yaw = (facing - 80.0F) * Mth.DEG_TO_RAD;
                    double y = pit.arena().statuePosition().y;
                    player.teleportTo(warden.getX() - Mth.sin(yaw) * 8.0, y, warden.getZ() + Mth.cos(yaw) * 8.0);
                    Vec3 mark = warden.slamMark(player.position());
                    float markYaw = SealWarden.yawTo(warden.position(), mark);
                    helper.assertTrue(Math.abs(Mth.wrapDegrees(markYaw - facing)) <= cone, "the mark in his cone: " + markYaw);
                    double distance = Math.hypot(mark.x - warden.getX(), mark.z - warden.getZ());
                    helper.assertTrue(Math.abs(distance - UnboundWardenMotion.SLAM_REACH) <= UnboundWarden.SLAM_SPREAD + 1.0E-3,
                            "the mark near his sword: " + distance);
                    helper.assertTrue(warden.strike(UnboundAttack.SLAM, player), "the slam starts");
                })
                .thenWaitUntil(() -> {
                    helper.assertTrue(Math.abs(Mth.wrapDegrees(warden.getYRot() - facing)) <= cone,
                            "turned past his cone: " + warden.getYRot());
                    helper.assertFalse(warden.attackRunner().isRunning(), "the slam ends");
                })
                .thenExecute(() -> pit.done(player))
                .thenSucceed();
    }

    /** The middle of {@code arc}'s wedge, degrees from the aim. */
    private static float middle(SwordArc arc) {
        return (arc.fromDeg() + arc.toDeg()) / 2.0F;
    }

    /** A distance at {@code angle} where {@code arc}'s blade crosses a fighter standing on his floor (the middle of where it does). */
    private static double reach(SwordArc arc, float angle) {
        double radians = Math.toRadians(angle);
        double near = -1.0;
        double far = -1.0;
        for (double distance = 3.0; distance <= arc.tipDist() + 0.5; distance += 0.1) {
            if (arc.hits(Math.sin(radians) * distance, Math.cos(radians) * distance, 0.0, 1.8)) {
                near = near < 0.0 ? distance : near;
                far = distance;
            }
        }
        if (near < 0.0) {
            throw new GameTestAssertException("the blade never reaches the floor at " + angle);
        }
        return (near + far) / 2.0;
    }

    /** One arena for a test of his attacks, with players that stand through them. */
    private record Pit(GameTestHelper helper, ServerLevel level, WardenSite site, WardenArena arena) {
        static Pit create(GameTestHelper helper, String name) {
            ServerLevel level = helper.getLevel();
            WardenSite site = new WardenSite(helper.absolutePos(new BlockPos(1, HEIGHT, 1)), Direction.SOUTH);
            forceChunks(level, site, true);
            buildArena(level, site);
            WardenArena arena = WardenArenas.of(level).add(level, "gametest_" + name, WardenKind.UNBOUND, site);
            return new Pit(helper, level, site, arena);
        }

        ServerPlayer player() {
            ServerPlayer player = UnboundWardenGameTests.player(helper, site, 0.5, 14.0);
            // A mock player is never ticked by a connection, so its spawn protection would never run out.
            for (int i = 0; i <= 60; i++) {
                player.tick();
            }
            player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            player.setHealth(400.0F);
            return player;
        }

        UnboundWarden wake() {
            helper.assertTrue(arena.wake(level, false), "wakes");
            return (UnboundWarden) arena.warden(level);
        }

        /** Puts {@code player} {@code distance} out at {@code angle} degrees from his facing (positive: his left). */
        void around(UnboundWarden warden, ServerPlayer player, float angle, double distance) {
            float yaw = (warden.getYRot() - angle) * Mth.DEG_TO_RAD;
            player.teleportTo(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
        }

        /**
         * Once he is awake, {@code start} starts an attack; then {@code each} gets the attack's tick once a tick (-1 when
         * none runs) until it returns true, and the test succeeds.
         */
        void fight(UnboundWarden warden, Runnable start, IntPredicate each) {
            boolean[] state = {false, false};
            helper.onEachTick(() -> {
                if (state[1]) {
                    return;
                }
                if (!state[0]) {
                    if (warden.state() == WardenState.ACTIVE) {
                        start.run();
                        state[0] = true;
                    }
                    return;
                }
                if (each.test(warden.attackRunner().ticks())) {
                    state[1] = true;
                    helper.succeed();
                }
            });
        }

        void done(ServerPlayer... players) {
            arena.reset(level);
            SealWarden warden = arena.warden(level);
            WardenArenas.of(level).remove(level, arena.id());
            if (warden != null) {
                warden.discard();
            }
            for (ServerPlayer player : players) {
                GameTestPlayers.remove(helper, player);
            }
            clearArena(level, site);
            forceChunks(level, site, false);
        }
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
