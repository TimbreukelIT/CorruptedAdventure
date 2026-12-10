package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.UnboundWardenConfig;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;

import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * What The Unbound Warden does to The Chained Pit (server): the drawbridge pulled up at the awakening, the small
 * platforms breaking in phase 2, the socket platforms falling and the centre shrinking in phase 3. Everything is
 * announced first, and the arena's restore puts it all back. Not saved: after a reload the phase's schedule starts
 * again, and what already fell stays fallen.
 */
final class UnboundArenaScript {
    /** The radius of the centre platform after each ring has crumbled: down to 7/15 of its width, as on the plate. */
    private static final double[] CENTRE_RINGS = {ChainedPitLayout.CENTRE_RADIUS * 0.84,
            ChainedPitLayout.CENTRE_RADIUS * 0.68, ChainedPitLayout.CENTRE_RADIUS * 0.47};
    /** North first (behind him), south, where the players came in, last. */
    private static final int[] SOCKET_ORDER = {0, 1, 3, 2};
    private static final int BRIDGE_ROW_TICKS = 6;
    /** One floor block in this many tumbles into the pit as a falling block; the rest just goes. */
    private static final int FALLING_ONE_IN = 3;
    /** A platform goes from its outer edge (where the chains held it) inward over this many ticks (MOTION §3 M4). */
    private static final int CRUMBLE_TICKS = 8;
    /** Its outer edge already sags away this many ticks before it falls ... */
    private static final int SAG_TICKS = 20;
    /** ... the floor this far in from the edge, one block in this many. */
    private static final double SAG_DEPTH = 1.2;
    private static final int SAG_ONE_IN = 4;

    private record Pending(Predicate<ChainedPitLayout.Column> columns, double ring, int due) {
    }

    /** One column's blocks, going on {@code due}. */
    private record Crumble(List<BlockPos> blocks, @Nullable BlockPos floor, int due) {
    }

    private final List<Pending> pending = new ArrayList<>();
    private final List<Crumble> crumbling = new ArrayList<>();
    private int ticks;
    private int scheduledPhase = 1;

    void reset() {
        pending.clear();
        crumbling.clear();
        ticks = 0;
        scheduledPhase = 1;
    }

    /** During the awakening: the drawbridge goes up row by row from the gate side, so nobody on it is surprised. */
    void pullUpDrawbridge(ServerLevel level, WardenArena arena, int wakeTick) {
        if (wakeTick % BRIDGE_ROW_TICKS != 0) {
            return;
        }
        int z = ChainedPitLayout.GATE_Z - wakeTick / BRIDGE_ROW_TICKS;
        if (z < ChainedPitLayout.DRAWBRIDGE_FROM_Z) {
            return;
        }
        for (int x = -2; x <= 2; x++) {
            if (ChainedPitLayout.columnAt(x, z).part() != ChainedPitLayout.Part.DRAWBRIDGE) {
                continue;
            }
            for (int y = -1; y <= ChainedPitLayout.RIM_Y; y++) {
                remove(level, arena.site().world(x, y, z));
            }
        }
        level.playSound(null, arena.site().world(0, 0, z), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2.0F, 0.6F);
    }

    void tick(ServerLevel level, WardenArena arena, int phase) {
        ticks++;
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        while (scheduledPhase < phase) {
            scheduledPhase++;
            schedule(scheduledPhase, config);
        }
        int warn = config.breakWarnTicks.get();
        for (Iterator<Pending> it = pending.iterator(); it.hasNext(); ) {
            Pending next = it.next();
            if (ticks >= next.due()) {
                collapse(level, arena, next);
                it.remove();
            } else {
                if (ticks >= next.due() - warn && (next.due() - ticks) % 5 == 0) {
                    announce(level, arena, next);
                }
                if (ticks == next.due() - SAG_TICKS) {
                    sag(level, arena, next);
                }
            }
        }
        for (Iterator<Crumble> it = crumbling.iterator(); it.hasNext(); ) {
            Crumble next = it.next();
            if (ticks >= next.due()) {
                crumble(level, next);
                it.remove();
            }
        }
    }

    private void schedule(int phase, UnboundWardenConfig config) {
        int warn = config.breakWarnTicks.get();
        if (phase == 2) {
            int interval = config.betweenBreakIntervalTicks.get();
            for (int i = 0; i < 4; i++) {
                ChainedPitLayout.Part part = ChainedPitLayout.Part.between(i);
                pending.add(new Pending(column -> column.part() == part, 0, ticks + warn + interval * (i + 1)));
            }
        } else if (phase == 3) {
            // Whatever of phase 2 still stands goes at once (after its warning).
            pending.clear();
            pending.add(new Pending(column -> column.part().ordinal() >= ChainedPitLayout.Part.BETWEEN_NORTH_EAST.ordinal()
                    && column.part().ordinal() <= ChainedPitLayout.Part.BETWEEN_NORTH_WEST.ordinal(), 0, ticks + warn));
            int due = ticks + warn;
            for (int index : SOCKET_ORDER) {
                due += config.socketFallIntervalTicks.get();
                ChainedPitLayout.Part part = ChainedPitLayout.Part.socket(index);
                pending.add(new Pending(column -> column.part() == part, 0, due));
            }
            for (double ring : CENTRE_RINGS) {
                due += config.centreShrinkIntervalTicks.get();
                pending.add(new Pending(column -> column.part() == ChainedPitLayout.Part.CENTRE && column.distance() > ring,
                        ring, due));
            }
        }
    }

    private interface Visitor {
        void visit(BlockPos pos, BlockState state, int localX, int localY, int localZ);
    }

    private static void forEachBlock(ServerLevel level, WardenArena arena, Predicate<ChainedPitLayout.Column> columns,
                                     Visitor visitor) {
        int reach = (int) Math.ceil(ChainedPitLayout.ARENA_RADIUS);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                ChainedPitLayout.Column column = ChainedPitLayout.columnAt(x, z);
                if (column.part() == ChainedPitLayout.Part.NONE || !columns.test(column)) {
                    continue;
                }
                for (int y = ChainedPitLayout.PLATFORM_BOTTOM; y <= ChainedPitLayout.RIM_Y + 1; y++) {
                    BlockPos pos = arena.site().world(x, y, z);
                    BlockState state = level.getBlockState(pos);
                    if (!state.isAir()) {
                        visitor.visit(pos, state, x, y, z);
                    }
                }
            }
        }
    }

    /** White cracks over the doomed floor and the clank of a straining chain. */
    private static void announce(ServerLevel level, WardenArena arena, Pending doomed) {
        List<BlockPos> floor = new ArrayList<>();
        forEachBlock(level, arena, doomed.columns(), (pos, state, x, y, z) -> {
            if (y == -1) {
                floor.add(pos);
            }
        });
        if (floor.isEmpty()) {
            return;
        }
        for (int i = 0; i < floor.size(); i += 3) {
            BlockPos pos = floor.get((i + level.random.nextInt(3)) % floor.size());
            UnboundEffects.burst(level, UnboundEffects.CRACK, Vec3.atBottomCenterOf(pos).add(0.0, 1.1, 0.0), 2, 0.35, 0.05, 0.35);
        }
        level.playSound(null, floor.get(level.random.nextInt(floor.size())), SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 2.0F, 0.5F);
    }

    /** Before it falls, the doomed floor's outer edge already tumbles away here and there. */
    private static void sag(ServerLevel level, WardenArena arena, Pending doomed) {
        double[] outer = {0.0};
        forEachBlock(level, arena, doomed.columns(), (pos, state, x, y, z) -> outer[0] = Math.max(outer[0], Math.hypot(x, z)));
        forEachBlock(level, arena, doomed.columns(), (pos, state, x, y, z) -> {
            if (y == -1 && Math.hypot(x, z) >= outer[0] - SAG_DEPTH && state.getFluidState().isEmpty()
                    && level.random.nextInt(SAG_ONE_IN) == 0) {
                tumble(level, pos, state);
            }
        });
    }

    /**
     * The doomed part goes column by column, from its outer edge (where the chains held it) inward over
     * {@link #CRUMBLE_TICKS}; the centre's radius shrinks at once, so he and the slam's mark already keep to the new edge.
     */
    private void collapse(ServerLevel level, WardenArena arena, Pending doomed) {
        Map<Long, List<BlockPos>> columns = new HashMap<>();
        Map<Long, BlockPos> floors = new HashMap<>();
        Map<Long, Double> reach = new HashMap<>();
        double[] span = {Double.MAX_VALUE, 0.0};
        forEachBlock(level, arena, doomed.columns(), (pos, state, x, y, z) -> {
            long key = ((long) x << 32) ^ (z & 0xffffffffL);
            columns.computeIfAbsent(key, k -> new ArrayList<>()).add(pos);
            if (y == -1) {
                floors.put(key, pos);
            }
            double distance = Math.hypot(x, z);
            reach.put(key, distance);
            span[0] = Math.min(span[0], distance);
            span[1] = Math.max(span[1], distance);
        });
        double width = Math.max(1.0, span[1] - span[0]);
        columns.forEach((key, blocks) -> {
            int delay = (int) Math.round((span[1] - reach.get(key)) / width * CRUMBLE_TICKS);
            crumbling.add(new Crumble(blocks, floors.get(key), ticks + delay));
        });
        if (!floors.isEmpty()) {
            BlockPos middle = floors.values().iterator().next();
            level.playSound(null, middle, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.4F);
            level.playSound(null, middle, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        }
        arena.setValue(UnboundWarden.VALUE_CENTRE_RADIUS, centreAfter(arena.value(UnboundWarden.VALUE_CENTRE_RADIUS), doomed.ring()));
    }

    /**
     * The centre's radius after a part with {@code ring} (0: not the centre) went, from {@code now} (0: whole). It only
     * shrinks: after a reload the schedule starts again, and an outer ring that already fell must not widen it back.
     */
    static float centreAfter(float now, double ring) {
        return ring > 0.0 && (now <= 0.0F || ring < now) ? (float) ring : now;
    }

    /** One column goes: some of its floor tumbles into the pit for all to see, the rest breaks away in dust. */
    private static void crumble(ServerLevel level, Crumble column) {
        for (BlockPos pos : column.blocks()) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (pos.equals(column.floor()) && state.getFluidState().isEmpty() && level.random.nextInt(FALLING_ONE_IN) == 0) {
                tumble(level, pos, state);
            } else {
                remove(level, pos);
            }
        }
        if (column.floor() != null && level.random.nextInt(3) == 0) {
            UnboundEffects.burst(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()),
                    Vec3.atCenterOf(column.floor()), 6, 0.4, 0.3, 0.4);
        }
    }

    /** Lets the block fall; with rock or a chain right under it, it would land in its own place again: it breaks away. */
    private static void tumble(ServerLevel level, BlockPos pos, BlockState state) {
        if (!FallingBlock.isFree(level.getBlockState(pos.below()))) {
            remove(level, pos);
            UnboundEffects.burst(level, new BlockParticleOption(ParticleTypes.BLOCK, state), Vec3.atCenterOf(pos), 6, 0.4, 0.3, 0.4);
            return;
        }
        FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
        falling.disableDrop();
    }

    private static void remove(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
