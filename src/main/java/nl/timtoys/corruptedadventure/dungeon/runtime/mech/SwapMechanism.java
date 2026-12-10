package nl.timtoys.corruptedadventure.dungeon.runtime.mech;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanism;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * {@code swap}: every block of the box is the closed state ({@code args.closed}, a block state as in commands, in the
 * plan's frame) or the open one ({@code args.open}, default air): a gate, a door, a portcullis, a barrier. Optional
 * {@code args.sound} (a sound event id) replaces the heavy stone grind. A player in a closing gate is pushed out on its
 * facing side.
 */
final class SwapMechanism implements Mechanism {
    static final String TYPE = "swap";
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Map<String, BlockState> PARSED = new ConcurrentHashMap<>();
    private static final Set<String> BAD = ConcurrentHashMap.newKeySet();

    @Override
    public void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant) {
        BlockState local = state(spec, open ? spec.args().getOrDefault("open", "minecraft:air") : spec.args().get("closed"));
        if (local == null) {
            return;
        }
        BoundingBox box = plan.site().world(spec.box());
        boolean changed = false;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = Block.updateFromNeighbourShapes(local.rotate(level, pos, plan.site().rotation()), level, pos);
            if (level.getBlockState(pos) != state) {
                level.setBlock(pos, state, Block.UPDATE_ALL);
                changed = true;
            }
        }
        if (!open && changed) {
            pushOut(level, box, plan.site().rotation().rotate(spec.facing()));
        }
        if (changed && !instant) {
            BlockPos middle = BlockPos.containing(box.getCenter().getX(), box.getCenter().getY(), box.getCenter().getZ());
            level.playSound(null, middle, sound(spec, open), SoundSource.BLOCKS, 1.5F, open ? 0.55F : 0.45F);
        }
    }

    @Nullable
    private static BlockState state(MechanismSpec spec, @Nullable String text) {
        if (text == null) {
            LOGGER.warn("Dungeon mechanism {} ({}) has no closed state", spec.id(), TYPE);
            return null;
        }
        BlockState cached = PARSED.get(text);
        if (cached != null || BAD.contains(text)) {
            return cached;
        }
        try {
            BlockState state = BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), text, false).blockState();
            PARSED.put(text, state);
            return state;
        } catch (CommandSyntaxException e) {
            if (BAD.add(text)) {
                LOGGER.warn("Dungeon mechanism {}: bad block state {}: {}", spec.id(), text, e.getMessage());
            }
            return null;
        }
    }

    private static SoundEvent sound(MechanismSpec spec, boolean open) {
        String id = spec.args().get("sound");
        ResourceLocation location = id == null ? null : ResourceLocation.tryParse(id);
        SoundEvent custom = location == null ? null : BuiltInRegistries.SOUND_EVENT.get(location);
        if (custom != null) {
            return custom;
        }
        return open ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND;
    }

    /** Whoever stands in the closed gate steps out to the side it faces (or up, if that is blocked). */
    private static void pushOut(ServerLevel level, BoundingBox box, Direction facing) {
        AABB area = AABB.of(box);
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, area)) {
            if (level.noCollision(player)) {
                continue;
            }
            if (!stepOut(level, player, facing.getStepX(), 0, facing.getStepZ())) {
                stepOut(level, player, 0, 1, 0);
            }
        }
    }

    /** Up to 4 blocks along (dx, dy, dz) to the first place the player fits; false when there is none (or no step). */
    private static boolean stepOut(ServerLevel level, ServerPlayer player, int dx, int dy, int dz) {
        if (dx == 0 && dy == 0 && dz == 0) {
            return false;
        }
        for (int step = 1; step <= 4; step++) {
            if (level.noCollision(player, player.getBoundingBox().move(dx * step, dy * step, dz * step))) {
                player.teleportTo(player.getX() + dx * step, player.getY() + dy * step, player.getZ() + dz * step);
                player.resetFallDistance();
                return true;
            }
        }
        return false;
    }
}
