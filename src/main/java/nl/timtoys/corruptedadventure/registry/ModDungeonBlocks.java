package nl.timtoys.corruptedadventure.registry;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.block.dungeon.MistBarrierBlock;
import nl.timtoys.corruptedadventure.block.dungeon.SealHearthBlock;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;

import java.util.List;

/**
 * The dungeon blocks (D5b): seal hearth, veil lamp and veil mist. Own registers like {@link ModWardens}, so they stay
 * out of the ring tabs and the block loot of {@link ModBlocks}; they show in their own creative tab
 * ({@link ModCreativeTabs#DUNGEON}) for building and the studio. A survival player never gets one: unbreakable, no
 * drop, no recipe.
 */
public final class ModDungeonBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CorruptedAdventure.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CorruptedAdventure.MOD_ID);

    public static final DeferredBlock<SealHearthBlock> SEAL_HEARTH = BLOCKS.registerBlock("seal_hearth", SealHearthBlock::new,
            unbreakable(MapColor.STONE, SoundType.DEEPSLATE_BRICKS).noOcclusion().lightLevel(state -> 12));
    public static final DeferredBlock<VeilLampBlock> VEIL_LAMP = BLOCKS.registerBlock("veil_lamp", VeilLampBlock::new,
            unbreakable(MapColor.METAL, SoundType.LANTERN).noOcclusion()
                    .lightLevel(state -> state.getValue(VeilLampBlock.PHASE).light()));
    public static final DeferredBlock<MistBarrierBlock> VEIL_MIST_BARRIER = BLOCKS.registerBlock("veil_mist_barrier",
            MistBarrierBlock::new, unbreakable(MapColor.SNOW, SoundType.WOOL).noOcclusion()
                    .isViewBlocking((state, level, pos) -> false).isSuffocating((state, level, pos) -> false)
                    .isRedstoneConductor((state, level, pos) -> false));

    public static final DeferredItem<BlockItem> SEAL_HEARTH_ITEM = ITEMS.registerSimpleBlockItem(SEAL_HEARTH);
    public static final DeferredItem<BlockItem> VEIL_LAMP_ITEM = ITEMS.registerSimpleBlockItem(VEIL_LAMP);
    public static final DeferredItem<BlockItem> VEIL_MIST_BARRIER_ITEM = ITEMS.registerSimpleBlockItem(VEIL_MIST_BARRIER);

    private ModDungeonBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    /** The dungeon tab's items, in registration order. */
    public static List<Item> items() {
        return ITEMS.getEntries().stream().<Item>map(DeferredHolder::get).toList();
    }

    /** Unbreakable in survival, proof against explosions and pistons, no drop, no mob spawns on top. */
    private static BlockBehaviour.Properties unbreakable(MapColor color, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(color).sound(sound).strength(-1.0F, 3600000.0F).noLootTable()
                .pushReaction(PushReaction.BLOCK).isValidSpawn((state, level, pos, type) -> false);
    }
}
