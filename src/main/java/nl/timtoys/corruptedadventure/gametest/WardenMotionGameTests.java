package nl.timtoys.corruptedadventure.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.dummy.DummyWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.StandOff;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoves;
import nl.timtoys.corruptedadventure.registry.ModWardens;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/**
 * The shared motion base of the seal wardens (MOTION MB-1 to MB-7), on the invisible dummy warden without an arena: the
 * damage falls on the server tick of the spec, a stun or death breaks an attack off, turning is capped and freezes at the
 * lock, the body is the yaw, walking speeds up and slows down, the stand-off does not twitch, and goals do not walk
 * during an attack. Each test lays a stone court of its own around the test position, in a batch of its own.
 */
@GameTestHolder(CorruptedAdventure.MOD_ID)
@PrefixGameTestTemplate(false)
public final class WardenMotionGameTests {
    private static final String TEMPLATE = "gametest/empty";
    private static final int TIMEOUT = 600;
    private static final int COURT = 14;
    /** The court lies this high above the test position, clear of the other tests, and goes again afterwards. */
    private static final int HEIGHT = 40;
    private static final int HEADROOM = 9;
    /** Ticks the melee goal walks before an attack starts. */
    private static final int WALK_TICKS = 25;
    /** Follows its target, locks on 5, hits once on 12 (MOTION MB-1's test spec). */
    private static final WardenAttackSpec STRIKE = WardenAttackSpec.of("strike", 24, 12, 20);

    private WardenMotionGameTests() {
    }

    // ------------------------------------------------------------------------------------------------ MB-1, MB-7

    @GameTest(template = TEMPLATE, batch = "motion_base_damage", timeoutTicks = TIMEOUT)
    public static void damageLandsOnTheActiveTick(GameTestHelper helper) {
        Court court = Court.create(helper);
        court.whenActive(warden -> {
            warden.setNoAi(true);
            LivingEntity victim = court.victim(0.0, 3.0);
            Hits hits = new Hits(victim);
            float full = victim.getHealth();
            court.check(warden.attackRunner().start(warden, STRIKE, hits, victim), "the attack starts");
            court.each(tick -> {
                if (tick < STRIKE.activeStart()) {
                    court.check(victim.getHealth() == full, "no damage before the blow, tick " + tick);
                } else {
                    court.check(victim.getHealth() < full, "damage on tick " + STRIKE.activeStart());
                    court.check(hits.landed.equals(List.of(STRIKE.activeStart())), "one hit: " + hits.landed);
                    court.succeed();
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_stun", timeoutTicks = TIMEOUT)
    public static void aStunTriggersTheFollowClipAndDealsNoDamage(GameTestHelper helper) {
        Court court = Court.create(helper);
        court.whenActive(warden -> {
            warden.setNoAi(true);
            LivingEntity victim = court.victim(0.0, 3.0);
            Hits hits = new Hits(victim);
            float full = victim.getHealth();
            warden.attackRunner().start(warden, STRIKE, hits, victim);
            court.each(tick -> {
                if (tick == 6) {
                    warden.stun(40);
                    court.check(!warden.attackRunner().isRunning(), "the stun breaks the attack off");
                    court.check(DummyWarden.STAGGER.equals(last(warden.triggered())),
                            "the stagger is triggered at once: " + warden.triggered());
                    court.check(Boolean.FALSE.equals(hits.completed), "ended, not completed");
                } else if (tick == STRIKE.activeEnd() + 8) {
                    court.check(hits.landed.isEmpty() && victim.getHealth() == full, "no damage: " + hits.landed);
                    court.succeed();
                }
            });
        });
    }

    /**
     * INT-M: a stun plants a walking warden (its move control does not tick while stunned, so it would walk on at its old
     * pace afterwards), a second stun only lasts longer (no new stagger from the kneel), and going to sleep stops the
     * triggered clip, also one that is no attack (a phase clip or stagger would else play on on the statue).
     */
    @GameTest(template = TEMPLATE, batch = "motion_base_reset", timeoutTicks = TIMEOUT)
    public static void aStunPlantsItAndSleepStopsItsClip(GameTestHelper helper) {
        Court court = Court.create(helper);
        court.whenActive(warden -> {
            WardenMoveControl move = (WardenMoveControl) warden.getMoveControl();
            int accel = warden.gait().accelTicks();
            Vec3 goal = court.at(0.0, COURT - 1.0);
            court.each(tick -> {
                if (tick <= accel) {
                    move.setWantedPosition(goal.x, goal.y, goal.z, 1.0);
                } else if (tick == accel + 1) {
                    court.check(move.currentSpeed() >= 0.9, "it walks: " + move.currentSpeed());
                    warden.stun(30);
                    court.check(move.currentSpeed() == 0.0, "the stun plants it: " + move.currentSpeed());
                } else if (tick == accel + 5) {
                    warden.stun(30);
                    court.check(warden.triggered().stream().filter(DummyWarden.STAGGER::equals).count() == 1,
                            "a second stun starts no new stagger: " + warden.triggered());
                } else if (tick == accel + 8) {
                    warden.sleep();
                    court.check(warden.stopped().contains(warden.attackController() + ":*"),
                            "sleep stops the triggered clip: " + warden.stopped());
                    court.succeed();
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_death", timeoutTicks = TIMEOUT)
    public static void deathMidAttackDealsNoMoreDamage(GameTestHelper helper) {
        Court court = Court.create(helper);
        WardenAttackSpec window = STRIKE.window(16);
        court.whenActive(warden -> {
            warden.setNoAi(true);
            LivingEntity victim = court.victim(0.0, 3.0);
            Hits hits = new Hits(victim);
            warden.attackRunner().start(warden, window, hits, victim);
            court.each(tick -> {
                if (tick == 13) {
                    court.check(hits.landed.equals(List.of(12, 13)), "two ticks of the window: " + hits.landed);
                    warden.hurt(helper.getLevel().damageSources().genericKill(), Float.MAX_VALUE);
                    court.check(warden.isDeadOrDying(), "dead");
                    court.check(!warden.attackRunner().isRunning(), "the death breaks the attack off");
                    court.check("death".equals(last(warden.triggered())), "death triggered: " + warden.triggered());
                } else if (tick == 20) {
                    court.check(hits.landed.equals(List.of(12, 13)), "no hits after death: " + hits.landed);
                    court.succeed();
                }
            });
        });
    }

    // ------------------------------------------------------------------------------------------------ MB-2, MB-3

    @GameTest(template = TEMPLATE, batch = "motion_base_turn", timeoutTicks = TIMEOUT)
    public static void rotationNeverExceedsTheCap(GameTestHelper helper) {
        Court court = Court.create(helper);
        WardenAttackSpec spec = WardenAttackSpec.of("track", 60, 50, 55);
        court.whenActive(warden -> {
            warden.setNoAi(true);
            ArmorStand mark = court.mark(150.0F, 6.0);
            warden.attackRunner().start(warden, spec, new Hits(null), mark);
            float[] last = {warden.getYRot()};
            court.each(tick -> {
                float turned = Math.abs(Mth.wrapDegrees(warden.getYRot() - last[0]));
                court.check(turned <= spec.trackDegPerTick() + 0.01F, "turned " + turned + " on tick " + tick);
                last[0] = warden.getYRot();
                if (tick == 40) {
                    court.check(Math.abs(Mth.wrapDegrees(warden.getYRot() - 150.0F)) < 1.0F,
                            "faces the mark: " + warden.getYRot());
                    court.succeed();
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_lock", timeoutTicks = TIMEOUT)
    public static void aimIsFrozenAfterTheLock(GameTestHelper helper) {
        Court court = Court.create(helper);
        WardenAttackSpec spec = WardenAttackSpec.of("aim", 40, 20, 30);
        court.whenActive(warden -> {
            warden.setNoAi(true);
            ArmorStand mark = court.mark(0.0F, 6.0);
            warden.attackRunner().start(warden, spec, new Hits(null), mark);
            float[] locked = {Float.NaN};
            court.each(tick -> {
                if (tick == 3) {
                    court.place(mark, 40.0F, 6.0);
                } else if (tick == spec.lockTick()) {
                    court.check(warden.attackRunner().isLocked(), "locked on " + spec.lockTick());
                    court.check(Math.abs(Mth.wrapDegrees(warden.getYRot() - 40.0F)) < 2.0F,
                            "followed the mark during the tell: " + warden.getYRot());
                    locked[0] = warden.getYRot();
                    court.place(mark, -60.0F, 6.0);
                } else if (tick > spec.lockTick()) {
                    court.check(warden.getYRot() == locked[0] && warden.attackRunner().aimYaw() == locked[0],
                            "the aim holds after the lock: " + warden.getYRot() + " on tick " + tick);
                    if (tick == spec.recoveryEnd() - 1) {
                        court.succeed();
                    }
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_body", timeoutTicks = TIMEOUT)
    public static void bodyFollowsYawEveryTick(GameTestHelper helper) {
        Court court = Court.create(helper);
        WardenAttackSpec spec = WardenAttackSpec.of("track", 60, 50, 55);
        court.whenActive(warden -> {
            ArmorStand mark = court.mark(-120.0F, 6.0);
            warden.attackRunner().start(warden, spec, new Hits(null), mark);
            court.each(tick -> {
                court.check(warden.yBodyRot == warden.getYRot(),
                        "body " + warden.yBodyRot + " against yaw " + warden.getYRot() + " on tick " + tick);
                court.check(Math.abs(Mth.wrapDegrees(warden.getYHeadRot() - warden.yBodyRot)) <= warden.getMaxHeadYRot() + 0.01F,
                        "head within " + warden.getMaxHeadYRot() + " of the body");
                if (tick == 30) {
                    court.succeed();
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_head", timeoutTicks = TIMEOUT)
    public static void theHeadHoldsOnTheBodyFromTheLockThroughTheBlow(GameTestHelper helper) {
        Court court = Court.create(helper);
        WardenAttackSpec spec = STRIKE.window(16);
        court.whenActive(warden -> {
            warden.setNoAi(true);
            warden.setYHeadRot(warden.yBodyRot + 20.0F);
            warden.setXRot(15.0F);
            warden.attackRunner().start(warden, spec, new Hits(null), null);
            court.each(tick -> {
                float head = Mth.wrapDegrees(warden.getYHeadRot() - warden.yBodyRot);
                if (tick < spec.lockTick()) {
                    court.check(Math.abs(head - 20.0F) < 0.01F, "the head is free before the lock: " + head);
                } else if (tick <= spec.activeEnd()) {
                    court.check(warden.getYHeadRot() == warden.yBodyRot, "head on the body on tick " + tick + ": " + head);
                    court.check(warden.getXRot() == 15.0F, "pitch held on tick " + tick + ": " + warden.getXRot());
                    // Whatever turns the head between two ticks, the runner puts it back.
                    warden.setYHeadRot(warden.yBodyRot + 20.0F);
                    warden.setXRot(-30.0F);
                } else {
                    court.check(Math.abs(head - 20.0F) < 0.01F && warden.getXRot() == -30.0F,
                            "the head is free again after the blow: " + head + ", pitch " + warden.getXRot());
                    court.succeed();
                }
            });
        });
    }

    // ------------------------------------------------------------------------------------------------ MB-4, MB-6

    @GameTest(template = TEMPLATE, batch = "motion_base_walk", timeoutTicks = TIMEOUT)
    public static void walkerRampsUpAndDown(GameTestHelper helper) {
        Court court = Court.create(helper);
        court.whenActive(warden -> {
            WardenMoveControl move = (WardenMoveControl) warden.getMoveControl();
            int accel = warden.gait().accelTicks();
            int decel = warden.gait().decelTicks();
            Vec3 goal = court.at(0.0, COURT - 1.0);
            Vec3 start = warden.position();
            move.setWantedPosition(goal.x, goal.y, goal.z, 1.0);
            court.each(tick -> {
                if (tick == 1) {
                    court.check(move.currentSpeed() < 0.3, "after one tick " + move.currentSpeed());
                } else if (tick == accel) {
                    court.check(move.currentSpeed() >= 0.9, "after " + accel + " ticks " + move.currentSpeed());
                    court.check(warden.position().distanceTo(start) > 0.2, "it walked");
                } else if (tick == accel + decel) {
                    court.check(move.currentSpeed() == 0.0, "stopped " + decel + " ticks later: " + move.currentSpeed());
                    court.succeed();
                    return;
                }
                if (tick < accel) {
                    move.setWantedPosition(goal.x, goal.y, goal.z, 1.0);
                } else if (tick > accel) {
                    court.check(move.currentSpeed() < 1.0, "slowing down on tick " + tick);
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_standoff", timeoutTicks = TIMEOUT)
    public static void standOffHasHysteresis(GameTestHelper helper) {
        Court court = Court.create(helper);
        court.whenActive(warden -> {
            WardenMoveControl move = (WardenMoveControl) warden.getMoveControl();
            StandOff standOff = new StandOff(5.0, 7.0);
            Vec3 goal = court.at(0.0, 5.5);
            int[] switches = {0};
            boolean[] walking = {true};
            court.each(tick -> {
                double distance = Math.hypot(goal.x - warden.getX(), goal.z - warden.getZ());
                boolean wants = standOff.wantsToMove(distance);
                if (wants != walking[0]) {
                    switches[0]++;
                    walking[0] = wants;
                }
                if (wants) {
                    move.setWantedPosition(goal.x, goal.y, goal.z, 1.0);
                }
                if (tick == 60) {
                    court.check(switches[0] == 1, "walks, stops once and stays: " + switches[0] + " switches");
                    court.check(move.currentSpeed() == 0.0, "standing");
                    court.succeed();
                }
            });
        });
    }

    @GameTest(template = TEMPLATE, batch = "motion_base_goals", timeoutTicks = TIMEOUT)
    public static void noWalkingDuringAnAttack(GameTestHelper helper) {
        Court court = Court.create(helper);
        WardenAttackSpec spec = WardenAttackSpec.of("hold", 40, 30, 36);
        court.whenActive(warden -> {
            ServerPlayer player = court.player(0.0, 12.0);
            warden.setTarget(player);
            Vec3[] start = {null};
            court.each(tick -> {
                if (tick == WALK_TICKS) {
                    court.check(warden.position().subtract(court.at(0.0, 0.0)).horizontalDistance() > 0.2,
                            "the melee goal walks toward its target");
                    court.check(warden.attackRunner().start(warden, spec, new Hits(null), player), "the attack starts");
                    start[0] = warden.position();
                } else if (tick > WALK_TICKS) {
                    double moved = warden.position().subtract(start[0]).horizontalDistance();
                    court.check(moved <= 0.05, "moved " + moved + " during the tell, tick " + (tick - WALK_TICKS));
                    if (tick - WALK_TICKS == spec.activeStart() - 1) {
                        court.succeed();
                    }
                }
            });
        });
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private static String last(List<String> list) {
        return list.isEmpty() ? null : list.getLast();
    }

    /** Records its damage ticks and hurts {@code victim} once per damage tick. */
    private static final class Hits implements WardenMoves<DummyWarden> {
        private final LivingEntity victim;
        private final List<Integer> landed = new ArrayList<>();
        private Boolean completed;

        private Hits(LivingEntity victim) {
            this.victim = victim;
        }

        @Override
        public void land(DummyWarden warden, int t, int index) {
            landed.add(t);
            if (victim != null) {
                victim.invulnerableTime = 0;
                victim.hurt(warden.damageSources().generic(), 2.0F);
            }
        }

        @Override
        public void end(DummyWarden warden, boolean completed) {
            this.completed = completed;
        }
    }

    /** A stone court around the test position with a dummy warden in its middle, facing +z, awake. */
    private static final class Court {
        private final GameTestHelper helper;
        private final DummyWarden warden;
        private final List<ServerPlayer> players = new ArrayList<>();
        private final List<LivingEntity> marks = new ArrayList<>();
        private Consumer<DummyWarden> onActive;
        private IntConsumer each;
        private long since;
        private boolean finished;

        private Court(GameTestHelper helper, DummyWarden warden) {
            this.helper = helper;
            this.warden = warden;
        }

        static Court create(GameTestHelper helper) {
            lay(helper, true);
            force(helper, true);
            DummyWarden warden = helper.spawn(ModWardens.DUMMY_WARDEN.get(), new BlockPos(0, HEIGHT + 1, 0));
            warden.setYRot(0.0F);
            warden.setYBodyRot(0.0F);
            warden.setYHeadRot(0.0F);
            warden.awaken();
            Court court = new Court(helper, warden);
            helper.onEachTick(court::tick);
            return court;
        }

        /** The stone floor with air above it, or air again. */
        private static void lay(GameTestHelper helper, boolean floor) {
            for (int x = -COURT; x <= COURT; x++) {
                for (int z = -COURT; z <= COURT; z++) {
                    helper.setBlock(x, HEIGHT, z, floor ? Blocks.STONE : Blocks.AIR);
                    for (int y = HEIGHT + 1; y <= HEIGHT + HEADROOM; y++) {
                        helper.setBlock(x, y, z, Blocks.AIR);
                    }
                }
            }
        }

        /** Entities tick only once the chunks two around theirs are loaded; the test server does not wait for that. */
        private static void force(GameTestHelper helper, boolean forced) {
            ChunkPos middle = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    helper.getLevel().setChunkForced(middle.x + x, middle.z + z, forced);
                }
            }
        }

        void whenActive(Consumer<DummyWarden> then) {
            onActive = then;
        }

        /** {@code then} gets the ticks since now, from 1, once a tick. */
        void each(IntConsumer then) {
            since = helper.getTick();
            each = then;
        }

        private void tick() {
            if (finished) {
                return;
            }
            try {
                if (onActive != null) {
                    if (warden.state() == WardenState.ACTIVE) {
                        Consumer<DummyWarden> then = onActive;
                        onActive = null;
                        then.accept(warden);
                    }
                } else if (each != null) {
                    each.accept((int) (helper.getTick() - since));
                }
            } catch (RuntimeException e) {
                cleanUp();
                throw e;
            }
        }

        /** The world position of a court spot, relative to the dummy's start (x, z). */
        Vec3 at(double x, double z) {
            return helper.absoluteVec(new Vec3(0.5 + x, HEIGHT + 1.0, 0.5 + z));
        }

        ServerPlayer player(double x, double z) {
            ServerPlayer player = GameTestPlayers.survival(helper);
            Vec3 spot = at(x, z);
            player.teleportTo(spot.x, spot.y, spot.z);
            players.add(player);
            return player;
        }

        /**
         * A still pig to hit: a fresh test player cannot be hurt in its first 60 ticks (spawn protection), and a pig needs
         * no peaceful exception.
         */
        LivingEntity victim(double x, double z) {
            Pig pig = helper.spawn(EntityType.PIG, new BlockPos(0, HEIGHT + 1, 0));
            pig.setNoAi(true);
            Vec3 spot = at(x, z);
            pig.teleportTo(spot.x, spot.y, spot.z);
            marks.add(pig);
            return pig;
        }

        /** An armor stand {@code distance} away at {@code yaw} as seen from the dummy's start. */
        ArmorStand mark(float yaw, double distance) {
            ArmorStand mark = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(0, HEIGHT + 1, 0));
            marks.add(mark);
            place(mark, yaw, distance);
            return mark;
        }

        void place(LivingEntity mark, float yaw, double distance) {
            float radians = yaw * Mth.DEG_TO_RAD;
            Vec3 spot = at(-Mth.sin(radians) * distance, Mth.cos(radians) * distance);
            mark.teleportTo(spot.x, spot.y, spot.z);
        }

        void check(boolean condition, String message) {
            helper.assertTrue(condition, message);
        }

        void succeed() {
            cleanUp();
            helper.succeed();
        }

        private void cleanUp() {
            if (finished) {
                return;
            }
            finished = true;
            warden.discard();
            marks.forEach(LivingEntity::discard);
            players.forEach(player -> GameTestPlayers.remove(helper, player));
            lay(helper, false);
            force(helper, false);
        }
    }
}
