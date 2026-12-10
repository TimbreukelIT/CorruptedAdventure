package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.EntityMobGriefingEvent;
import net.neoforged.neoforge.event.entity.living.LivingDestroyBlockEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.level.PistonEvent;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.protect.DungeonProtection;
import nl.timtoys.corruptedadventure.dungeon.protect.LightPlacing;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;

/**
 * The whole temple is protected (decision 15): in survival nobody breaks or places in it, and explosions, pistons, mob
 * griefing, grown trees and fluids from outside leave it alone. Creative players may do everything. Server-side; the
 * fight itself changes blocks directly.
 */
public final class TempleProtection {
    private TempleProtection() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(TempleProtection::onBreak);
        gameBus.addListener(TempleProtection::onPlace);
        gameBus.addListener(TempleProtection::onMultiPlace);
        gameBus.addListener(TempleProtection::onUseOnBlock);
        gameBus.addListener(TempleProtection::onUseItem);
        gameBus.addListener(TempleProtection::onExplosion);
        gameBus.addListener(TempleProtection::onPiston);
        gameBus.addListener(TempleProtection::onGriefing);
        gameBus.addListener(TempleProtection::onDestroy);
        gameBus.addListener(TempleProtection::onGrow);
    }

    public static boolean isProtected(LevelAccessor level, BlockPos pos) {
        return level instanceof ServerLevel serverLevel && ServerConfig.SPEC.isLoaded()
                && (ServerConfig.WARDENS.protectTemples.get() && WardenArenas.of(serverLevel).protects(pos)
                // dungeons (D4): the dungeon and its rock shell too.
                || DungeonProtection.protects(serverLevel, pos));
    }

    private static boolean mayNot(Entity entity, LevelAccessor level, BlockPos pos) {
        return !(entity instanceof Player player && player.isCreative()) && isProtected(level, pos);
    }

    private static void onBreak(BlockEvent.BreakEvent event) {
        if (mayNot(event.getPlayer(), event.getLevel(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    private static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (mayNot(event.getEntity(), event.getLevel(), event.getPos())
                // dungeons (D4): light sources may be placed in a temple with a dungeon (decision 35).
                && !LightPlacing.allows(event.getLevel(), event.getPos(), event.getPlacedBlock(),
                        event.getBlockSnapshot().getState(), event.getEntity())) {
            event.setCanceled(true);
        }
    }

    private static void onMultiPlace(BlockEvent.EntityMultiPlaceEvent event) {
        if (event.getReplacedBlockSnapshots().stream()
                .anyMatch(snapshot -> mayNot(event.getEntity(), event.getLevel(), snapshot.getPos()))) {
            event.setCanceled(true);
        }
    }

    /** The block keeps its own use (pedestals, doors); what is in the hand does nothing to the temple. */
    private static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        Direction face = event.getFace();
        if ((mayNot(event.getEntity(), event.getLevel(), event.getPos())
                || face != null && mayNot(event.getEntity(), event.getLevel(), event.getPos().relative(face)))
                // dungeons (D4): a light source is let through to its placing, which onPlace checks.
                && !LightPlacing.mayTry(event.getLevel(), face == null ? event.getPos() : event.getPos().relative(face),
                event.getItemStack())) {
            event.setUseItem(TriState.FALSE);
        }
    }

    /** Buckets look for their own block. */
    private static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getItemStack().getItem() instanceof BucketItem)) {
            return;
        }
        Player player = event.getEntity();
        HitResult hit = event.getLevel().clip(new ClipContext(player.getEyePosition(),
                player.getEyePosition().add(player.getViewVector(1.0F).scale(player.blockInteractionRange())),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        if (hit instanceof BlockHitResult block && block.getType() == HitResult.Type.BLOCK
                && (mayNot(player, event.getLevel(), block.getBlockPos())
                || mayNot(player, event.getLevel(), block.getBlockPos().relative(block.getDirection())))) {
            event.setCanceled(true);
        }
    }

    private static void onExplosion(ExplosionEvent.Detonate event) {
        event.getAffectedBlocks().removeIf(pos -> isProtected(event.getLevel(), pos));
    }

    private static void onPiston(PistonEvent.Pre event) {
        LevelAccessor level = event.getLevel();
        boolean touches = isProtected(level, event.getPos()) || isProtected(level, event.getFaceOffsetPos());
        var structure = event.getStructureHelper();
        if (!touches && structure != null && structure.resolve()) {
            Direction push = event.getPistonMoveType().isExtend ? event.getDirection() : event.getDirection().getOpposite();
            touches = structure.getToPush().stream().anyMatch(pos -> isProtected(level, pos) || isProtected(level, pos.relative(push)))
                    || structure.getToDestroy().stream().anyMatch(pos -> isProtected(level, pos));
        }
        if (touches) {
            event.setCanceled(true);
        }
    }

    private static void onGriefing(EntityMobGriefingEvent event) {
        Entity entity = event.getEntity();
        // The event has no position: a mob in a temple (or right beside it) breaks nothing.
        if (entity != null && !(entity instanceof Player)
                && (isProtected(entity.level(), entity.blockPosition()) || isProtected(entity.level(), entity.blockPosition().below()))) {
            event.setCanGrief(false);
        }
    }

    private static void onDestroy(LivingDestroyBlockEvent event) {
        if (mayNot(event.getEntity(), event.getEntity().level(), event.getPos())) {
            event.setCanceled(true);
        }
    }

    private static void onGrow(BlockGrowFeatureEvent event) {
        if (isProtected(event.getLevel(), event.getPos())) {
            event.setCanceled(true);
        }
    }
}
