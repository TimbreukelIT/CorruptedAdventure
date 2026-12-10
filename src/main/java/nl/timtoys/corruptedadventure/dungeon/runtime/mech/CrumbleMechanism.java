package nl.timtoys.corruptedadventure.dungeon.runtime.mech;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanism;
import nl.timtoys.corruptedadventure.entity.warden.arena.ArenaSnapshot;

import java.util.List;

/**
 * {@code crumble}: a floor that gives way. The first player on it starts it (the running dungeon counts
 * {@code crumbleDelayTicks}, with cracking and dust first, decision 31: always telegraphed); then every block falls as a
 * {@link FallingBlockEntity} that leaves nothing where it lands. Opening it instantly (after loading) only clears the
 * blocks; it never closes by itself: the section's reset puts the floor back from its snapshot.
 */
public final class CrumbleMechanism implements Mechanism {
    public static final String TYPE = "crumble";

    @Override
    public void apply(ServerLevel level, DungeonPlan plan, MechanismSpec spec, boolean open, boolean instant) {
        if (!open) {
            return;
        }
        BoundingBox box = plan.site().world(spec.box());
        boolean fell = false;
        for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                continue;
            }
            if (instant) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            } else {
                FallingBlockEntity falling = FallingBlockEntity.fall(level, pos.immutable(), state);
                falling.disableDrop();
                falling.dropItem = false;
                falling.addTag(ArenaSnapshot.TEMPORARY_TAG);
                fell = true;
            }
        }
        if (fell) {
            BlockPos middle = BlockPos.containing(box.getCenter().getX(), box.getCenter().getY(), box.getCenter().getZ());
            level.playSound(null, middle, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1.6F, 0.5F);
        }
    }

    /** A player stands on (or in) the floor's box. */
    public static boolean steppedOn(BoundingBox box, List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            BlockPos feet = player.blockPosition();
            if (!player.isSpectator() && player.isAlive() && feet.getX() >= box.minX() && feet.getX() <= box.maxX()
                    && feet.getZ() >= box.minZ() && feet.getZ() <= box.maxZ() && feet.getY() >= box.minY()
                    && feet.getY() <= box.maxY() + 1) {
                return true;
            }
        }
        return false;
    }

    /** The warning: a crack and dust from the floor's top ({@code start}), then dust and creaks until it goes. */
    public static void warn(ServerLevel level, BoundingBox box, boolean start) {
        BlockPos top = new BlockPos(box.getCenter().getX(), box.maxY(), box.getCenter().getZ());
        BlockState state = level.getBlockState(top);
        if (state.isAir()) {
            state = Blocks.STONE.defaultBlockState();
        }
        double width = box.getXSpan() / 2.0;
        double depth = box.getZSpan() / 2.0;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), top.getX() + 0.5, box.maxY() + 1.05,
                top.getZ() + 0.5, start ? 40 : 15, width * 0.6, 0.05, depth * 0.6, 0.0);
        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, state), top.getX() + 0.5, box.minY() - 0.1,
                top.getZ() + 0.5, start ? 20 : 10, width * 0.6, 0.0, depth * 0.6, 0.0);
        level.playSound(null, top, start ? SoundEvents.DEEPSLATE_BRICKS_BREAK : SoundEvents.GRAVEL_STEP, SoundSource.BLOCKS,
                start ? 1.2F : 0.8F, start ? 0.6F : 0.5F);
    }
}
