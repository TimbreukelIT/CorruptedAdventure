package nl.timtoys.corruptedadventure.dungeon.protect;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.registry.ModTags;
import org.jetbrains.annotations.Nullable;

/**
 * Decision 35: in a temple with a dungeon (the dungeon and its arena), players may place light sources (block tag
 * {@code corruptedadventure:dungeon_light_sources}: torches and lanterns); the dungeon remembers them and takes them away
 * at its reset. Everything else stays forbidden, breaking too. Temples without a dungeon keep decision 15 as it was.
 */
public final class LightPlacing {
    public static final TagKey<Block> LIGHT_SOURCES = ModTags.Blocks.DUNGEON_LIGHT_SOURCES;

    private LightPlacing() {
    }

    /** Whether the item is a light source that may be tried at {@code pos} (its placing is checked again then). */
    public static boolean mayTry(LevelAccessor level, BlockPos pos, ItemStack stack) {
        return stack.getItem() instanceof BlockItem item && item.getBlock().defaultBlockState().is(LIGHT_SOURCES)
                && level instanceof ServerLevel serverLevel && owner(serverLevel, pos) != null;
    }

    /**
     * Whether {@code placed} at {@code pos} is a light source in a temple with a dungeon, put into air; a survival
     * player's is remembered for the reset. Only into air: grass, snow, vines or a water source there belong to the
     * protected dungeon, and the reset puts air back where the light stood.
     */
    public static boolean allows(LevelAccessor level, BlockPos pos, BlockState placed, BlockState replaced,
                                 @Nullable Entity by) {
        if (!placed.is(LIGHT_SOURCES) || !replaced.isAir() || !(level instanceof ServerLevel serverLevel)) {
            return false;
        }
        DungeonInstance dungeon = owner(serverLevel, pos);
        if (dungeon == null) {
            return false;
        }
        if (!(by instanceof Player player && player.isCreative())) {
            dungeon.recordLight(pos);
        }
        return true;
    }

    /** The dungeon whose dungeon or arena protects {@code pos}. */
    @Nullable
    static DungeonInstance owner(ServerLevel level, BlockPos pos) {
        Dungeons dungeons = Dungeons.existing(level);
        if (dungeons == null) {
            return null;
        }
        String id = DungeonProtection.owner(level, pos);
        if (id != null) {
            return dungeons.find(id);
        }
        for (DungeonInstance dungeon : dungeons.all()) {
            WardenArena arena = dungeon.arena();
            if (arena != null && arena.protects(pos)) {
                return dungeon;
            }
        }
        return null;
    }
}
