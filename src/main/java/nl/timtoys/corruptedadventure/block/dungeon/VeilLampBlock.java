package nl.timtoys.corruptedadventure.block.dungeon;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSignals;
import org.jetbrains.annotations.Nullable;

/**
 * The veil lamp ({@code 31-concepten-grens-1-2.md} A6, "light makes fast"): a soul crystal in an iron cage, standing in
 * a niche or hanging. A right-click lights it for free: it burns {@code veilLampLitSeconds}, flickers
 * {@code veilLampFlickerSeconds} (light 12 and 6 by turns) and goes out; lighting it again restarts the time. A
 * {@link Phase#FIXED} lamp burns for good and ignores timers and clicks. Every light by a player and every going out
 * reports {@value #SIGNAL} to the dungeon runtime, which reads the lamp's state from the world.
 * <p>
 * Code may set {@link Phase#OFF} or {@link Phase#FIXED} with a plain {@code setBlock}: a timer still pending finds
 * nothing to do on those phases.
 */
public final class VeilLampBlock extends Block {
    public static final String SIGNAL = "veil_lamp";
    public static final EnumProperty<Phase> PHASE = EnumProperty.create("phase", Phase.class);
    public static final BooleanProperty HANGING = BlockStateProperties.HANGING;
    public static final MapCodec<VeilLampBlock> CODEC = simpleCodec(VeilLampBlock::new);
    /** The flicker is this many steps, dim first and bright last. */
    static final int FLICKER_STEPS = 6;
    /** Vanilla lantern's shapes, standing and hanging. */
    private static final VoxelShape STANDING_SHAPE = Shapes.or(
            Block.box(5.0, 0.0, 5.0, 11.0, 7.0, 11.0), Block.box(6.0, 7.0, 6.0, 10.0, 9.0, 10.0));
    private static final VoxelShape HANGING_SHAPE = Shapes.or(
            Block.box(5.0, 1.0, 5.0, 11.0, 8.0, 11.0), Block.box(6.0, 8.0, 6.0, 10.0, 10.0, 10.0));

    public VeilLampBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PHASE, Phase.OFF).setValue(HANGING, false));
    }

    /** Whether {@code state} is a veil lamp that gives its light circle: lit, flickering or fixed. */
    public static boolean isLit(BlockState state) {
        return state.getBlock() instanceof VeilLampBlock && state.getValue(PHASE) != Phase.OFF;
    }

    @Override
    protected MapCodec<VeilLampBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PHASE, HANGING);
    }

    /** Hangs when placed against a ceiling. The lamp needs no support: in a dungeon nothing round it can be broken. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(HANGING, context.getClickedFace() == Direction.DOWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HANGING) ? HANGING_SHAPE : STANDING_SHAPE;
    }

    /** Empty-handed or with an item (a torch is not placed then): the hand lights the lamp. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (state.getValue(PHASE) == Phase.FIXED) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server) {
            // A pending step of the old timer would cut the new one short.
            server.getBlockTicks().clearArea(new BoundingBox(pos));
            server.setBlock(pos, state.setValue(PHASE, Phase.LIT), Block.UPDATE_ALL);
            schedule(server, pos, Phase.LIT);
            server.playSound(null, pos, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 0.8F, 1.2F);
            DungeonSignals.fire(server, pos, SIGNAL, player instanceof ServerPlayer serverPlayer ? serverPlayer : null);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** Also starts the timer of a lamp set to a timed phase by a command or a structure. */
    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (level instanceof ServerLevel server) {
            schedule(server, pos, state.getValue(PHASE));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Phase phase = state.getValue(PHASE);
        Phase next = phase.next();
        if (next == phase) {
            return;
        }
        // onPlace schedules the next step.
        level.setBlock(pos, state.setValue(PHASE, next), Block.UPDATE_ALL);
        if (next == Phase.OFF) {
            level.playSound(null, pos, SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.8F, 0.8F);
            DungeonSignals.fire(level, pos, SIGNAL, null);
        }
    }

    private void schedule(ServerLevel level, BlockPos pos, Phase phase) {
        if (phase.timed() && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, phase == Phase.LIT ? litTicks() : flickerStepTicks());
        }
    }

    static int litTicks() {
        return ServerConfig.DUNGEON_BLOCKS.veilLampLitSeconds.get() * 20;
    }

    static int flickerStepTicks() {
        return Math.max(1, Math.round(ServerConfig.DUNGEON_BLOCKS.veilLampFlickerSeconds.get() * 20.0F / FLICKER_STEPS));
    }

    /**
     * The lamp's phase and its light: off (the faint glow of the empty cage), lit, the {@value #FLICKER_STEPS} flicker
     * steps (odd dim, even bright) and fixed.
     */
    public enum Phase implements StringRepresentable {
        OFF("off", 2),
        LIT("lit", 12),
        FLICKER_1("flicker_1", 6),
        FLICKER_2("flicker_2", 12),
        FLICKER_3("flicker_3", 6),
        FLICKER_4("flicker_4", 12),
        FLICKER_5("flicker_5", 6),
        FLICKER_6("flicker_6", 12),
        FIXED("fixed", 12);

        private final String name;
        private final int light;

        Phase(String name, int light) {
            this.name = name;
            this.light = light;
        }

        public int light() {
            return light;
        }

        public boolean flickering() {
            return ordinal() >= FLICKER_1.ordinal() && ordinal() <= FLICKER_6.ordinal();
        }

        /** Runs on a timer: lit and the flicker steps. */
        public boolean timed() {
            return this == LIT || flickering();
        }

        /** The phase after this one's timer; off and fixed stay. */
        public Phase next() {
            if (this == FLICKER_6) {
                return OFF;
            }
            return timed() ? values()[ordinal() + 1] : this;
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }
}
