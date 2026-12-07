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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.UnboundWardenConfig;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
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
    private static final int FALLING_ONE_IN = 7;

    private record Pending(Predicate<ChainedPitLayout.Column> columns, double ring, int due) {
    }

    private final List<Pending> pending = new ArrayList<>();
    private int ticks;
    private int scheduledPhase = 1;

    void reset() {
        pending.clear();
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
            } else if (ticks >= next.due() - warn && (next.due() - ticks) % 5 == 0) {
                announce(level, arena, next);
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
        void visit(BlockPos pos, BlockState state, int localY);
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
                        visitor.visit(pos, state, y);
                    }
                }
            }
        }
    }

    /** White cracks over the doomed floor and the clank of a straining chain. */
    private static void announce(ServerLevel level, WardenArena arena, Pending doomed) {
        List<BlockPos> floor = new ArrayList<>();
        forEachBlock(level, arena, doomed.columns(), (pos, state, y) -> {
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

    private static void collapse(ServerLevel level, WardenArena arena, Pending doomed) {
        List<BlockPos> gone = new ArrayList<>();
        forEachBlock(level, arena, doomed.columns(), (pos, state, y) -> {
            if (y == -1 && state.getFluidState().isEmpty() && level.random.nextInt(FALLING_ONE_IN) == 0) {
                // Some of the floor tumbles into the pit for all to see.
                FallingBlockEntity falling = FallingBlockEntity.fall(level, pos, state);
                falling.disableDrop();
            } else {
                remove(level, pos);
            }
            if (y == -1) {
                gone.add(pos);
            }
        });
        for (int i = 0; i < gone.size(); i += 4) {
            UnboundEffects.burst(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE_TILES.defaultBlockState()),
                    Vec3.atCenterOf(gone.get(i)), 8, 0.4, 0.3, 0.4);
        }
        if (!gone.isEmpty()) {
            BlockPos middle = gone.get(gone.size() / 2);
            level.playSound(null, middle, SoundEvents.CHAIN_BREAK, SoundSource.BLOCKS, 3.0F, 0.4F);
            level.playSound(null, middle, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 3.0F, 0.5F);
        }
        if (doomed.ring() > 0) {
            arena.setValue(UnboundWarden.VALUE_CENTRE_RADIUS, (float) doomed.ring());
        }
    }

    private static void remove(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }
}
