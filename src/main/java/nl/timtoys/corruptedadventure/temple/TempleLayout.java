package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The measures of a temple in local coordinates (see {@link TempleDesign}); boxes are inclusive block boxes.
 *
 * @param bounds    everything the generator writes; at most {@value #MAX_REACH} blocks from local 0 sideways
 * @param arena     who is inside: fights along at the awakening, is thrown out later
 * @param statue    where the warden sleeps (its feet); it faces +Z
 * @param pedestals the four seal pedestals; the generator places a {@code SealPedestalBlock} on each
 * @param gates     openings that fill when the warden wakes and open again with the restore
 * @param restore   boxes saved at the awakening and put back exactly after the fight (floor, pillars, platforms,
 *                  everything the fight may change, flowing fluids included); the gates are added by the arena
 * @param protect   boxes nobody breaks or builds in (survival); empty means {@code bounds}
 * @param exit      outside the gates: where intruders and thrown out fighters land (feet)
 */
public record TempleLayout(BoundingBox bounds, BoundingBox arena, BlockPos statue, List<BlockPos> pedestals,
                           List<Gate> gates, List<BoundingBox> restore, List<BoundingBox> protect, BlockPos exit) {
    /** Vanilla references a structure from at most 8 chunks away from its start chunk. */
    public static final int MAX_REACH = 112;
    public static final int PEDESTALS = 4;

    /** An opening and what closes it (the state as seen with the front towards +Z). */
    public record Gate(BoundingBox box, BlockState closed) {
    }

    public TempleLayout {
        if (pedestals.size() != PEDESTALS) {
            throw new IllegalArgumentException("A temple has " + PEDESTALS + " seal pedestals, got " + pedestals.size());
        }
        if (bounds.minX() < -MAX_REACH || bounds.maxX() > MAX_REACH || bounds.minZ() < -MAX_REACH || bounds.maxZ() > MAX_REACH) {
            throw new IllegalArgumentException("Temple bounds reach more than " + MAX_REACH + " blocks from the middle");
        }
        pedestals = List.copyOf(pedestals);
        gates = List.copyOf(gates);
        restore = List.copyOf(restore);
        protect = protect.isEmpty() ? List.of(bounds) : List.copyOf(protect);
    }

    boolean arenaContains(Vec3 local) {
        // Local Vec3s are measured from the middle of block 0 sideways and from its bottom up.
        return local.x >= arena.minX() - 0.5 && local.x <= arena.maxX() + 0.5
                && local.y >= arena.minY() && local.y <= arena.maxY() + 1.0
                && local.z >= arena.minZ() - 0.5 && local.z <= arena.maxZ() + 0.5;
    }
}
