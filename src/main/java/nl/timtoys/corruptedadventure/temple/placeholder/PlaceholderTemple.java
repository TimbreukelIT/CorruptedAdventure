package nl.timtoys.corruptedadventure.temple.placeholder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;

import java.util.List;

/**
 * The stand-in temple of a kind without a design of its own yet: a walled round court (31 across) with one gate in
 * front, the four pedestals and a short forecourt. Also the example of how a design is written.
 */
public final class PlaceholderTemple implements TempleDesign {
    private static final int RADIUS = 15;
    private static final int WALL = 17;
    private static final int HEIGHT = 7;
    private static final int GATE = 2;

    private final TempleLayout layout = new TempleLayout(
            new BoundingBox(-WALL, -4, -WALL, WALL, 12, WALL + 7),
            new BoundingBox(-RADIUS, -1, -RADIUS, RADIUS, 11, RADIUS),
            BlockPos.ZERO,
            List.of(new BlockPos(8, 0, 8), new BlockPos(-8, 0, 8), new BlockPos(-8, 0, -8), new BlockPos(8, 0, -8)),
            List.of(new TempleLayout.Gate(new BoundingBox(-GATE, 0, WALL - 1, GATE, HEIGHT, WALL - 1),
                    Blocks.IRON_BARS.defaultBlockState().setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true))),
            List.of(new BoundingBox(-RADIUS, -3, -RADIUS, RADIUS, 8, RADIUS)),
            List.of(),
            new BlockPos(0, 0, WALL + 4));

    @Override
    public TempleLayout layout() {
        return layout;
    }

    /** The court is round: the corners of the arena box lie outside its wall. */
    @Override
    public boolean inArena(Vec3 local) {
        double reach = RADIUS + 0.5;
        return local.x * local.x + local.z * local.z <= reach * reach
                && local.y >= layout.arena().minY() && local.y <= layout.arena().maxY() + 1.0;
    }

    @Override
    public void build(TempleCanvas canvas) {
        BlockState stone = Blocks.STONE_BRICKS.defaultBlockState();
        BlockState floor = Blocks.SMOOTH_STONE.defaultBlockState();
        canvas.columns((x, z) -> {
            double radius = Math.sqrt(x * x + z * z);
            boolean passage = Math.abs(x) <= GATE && z > 0;
            boolean forecourt = Math.abs(x) <= GATE + 2 && z > RADIUS - 1;
            if (radius > WALL + 0.5 && !forecourt) {
                return;
            }
            // A solid base, so it never hangs over a cliff.
            canvas.fill(x, -4, z, x, -2, z, stone);
            canvas.set(x, -1, z, floor);
            canvas.fill(x, 0, z, x, 11, z, Blocks.AIR.defaultBlockState());
            if (radius > RADIUS + 0.5 && radius <= WALL + 0.5 && !passage) {
                canvas.fill(x, 0, z, x, HEIGHT, z, stone);
            }
        });
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }
}
