package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.gen.BlockSite;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.gen.StairAudit;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterBlocks;
import nl.timtoys.corruptedadventure.temple.veil.VeilGully;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * De Onderkerk without a world, for the unit tests: on made-up land, with a walker that knows the cloister round it (what
 * the generator keeps, the temple's own blocks or the gully and the land, stand for the world there).
 */
final class VeilPlans {
    /** A cloister at the lowest origin, facing east, off the world's origin. */
    static final WardenSite SITE = new WardenSite(new BlockPos(-2210, 40, 1371), Direction.EAST);
    /** The land of ring 2 round a cloister sunk {@code SUNK} deep. */
    static final int LAND = 14;

    private VeilPlans() {
    }

    static DungeonSite site() {
        return new DungeonSite(WardenKind.VEIL, SITE, Map.of());
    }

    static DungeonPlan plan(TerrainProbe terrain) {
        return VeilDungeonBlueprint.INSTANCE.embed(site(), terrain, 20261210L);
    }

    static DungeonPlan plan() {
        return plan(SamplePlans.flat(LAND));
    }

    /**
     * What the cloister and the land put where the dungeon's elements put nothing, for the stair audit: the temple's own
     * block, else rock under the land's surface and air over it.
     */
    static StairAudit.Around around(TerrainProbe terrain) {
        return p -> {
            BlockState temple = VeilCloisterBlocks.stateAt(p.getX(), p.getY(), p.getZ());
            if (temple != null) {
                return BlockSite.voxel(temple);
            }
            return p.getY() < land(terrain, p.getX(), p.getZ()) ? Voxel.of(Role.STRATA) : Voxel.AIR;
        };
    }

    /**
     * The gully's bed in it and round the cloister, the land beyond. The bed as {@code VeilCloisterDesign} lays it: no
     * higher than the land, never under the court's level.
     */
    static int land(TerrainProbe terrain, int x, int z) {
        if (VeilGully.bed().distance(x, z) <= 0.0 || Math.max(Math.abs(x), Math.abs(z)) <= 26 && Math.abs(x) <= 4) {
            return Math.min(VeilGully.height(z), Math.max(0, terrain.floor(x, z)));
        }
        return terrain.surface(x, z);
    }

    /** What stands at a local position once everything is built: the dungeon's roles, else the temple, else the land. */
    static final class World {
        private final DungeonPlan plan;
        private final Map<Long, RoleBuffer> roles;
        private final TerrainProbe terrain;
        private final Set<String> open;

        World(DungeonPlan plan, TerrainProbe terrain, Set<String> open) {
            this.plan = plan;
            this.roles = SamplePlans.roles(plan);
            this.terrain = terrain;
            this.open = open;
        }

        /** The role there; shell as nothing (it only fills caves, and the test land has none). */
        Voxel voxel(BlockPos p) {
            Voxel v = SamplePlans.at(plan, roles, p.getX(), p.getY(), p.getZ());
            return v.role() == Role.SHELL ? Voxel.KEEP : v;
        }

        /** Nothing in the way of a body here. */
        boolean free(BlockPos p) {
            MechanismSpec gate = gateAt(p);
            if (gate != null) {
                return open.contains(gate.id());
            }
            Voxel v = voxel(p);
            if (v != Voxel.KEEP) {
                return v.role().open() || v.form() == Form.CARPET;
            }
            BlockState temple = VeilCloisterBlocks.stateAt(p.getX(), p.getY(), p.getZ());
            if (temple != null) {
                return temple.isAir() || temple.getBlock() instanceof LanternBlock;
            }
            return p.getY() >= land(p.getX(), p.getZ());
        }

        /** Something to stand on here (a grate counts, a rail or an open gate does not). */
        boolean solid(BlockPos p) {
            if (gateAt(p) != null) {
                return false;
            }
            Voxel v = voxel(p);
            if (v != Voxel.KEEP) {
                if (v.role() == Role.RAIL && v.form() == Form.PANE) {
                    return true;
                }
                return !v.role().open() && v.form() != Form.WALL && v.form() != Form.PANE && v.form() != Form.FENCE;
            }
            BlockState temple = VeilCloisterBlocks.stateAt(p.getX(), p.getY(), p.getZ());
            if (temple != null) {
                return !temple.isAir() && !(temple.getBlock() instanceof IronBarsBlock);
            }
            return p.getY() < land(p.getX(), p.getZ());
        }

        boolean stands(BlockPos feet) {
            return solid(feet.below()) && free(feet) && free(feet.above());
        }

        int land(int x, int z) {
            return VeilPlans.land(terrain, x, z);
        }

        private MechanismSpec gateAt(BlockPos p) {
            for (MechanismSpec m : plan.mechanisms()) {
                if (m.type().equals("swap") && m.box().isInside(p)) {
                    return m;
                }
            }
            return null;
        }

        /** Everywhere the walker gets from {@code start}: a step at most one up or down, two free to stand. */
        Set<BlockPos> walk(BlockPos start) {
            Set<BlockPos> reached = new HashSet<>();
            ArrayDeque<BlockPos> queue = new ArrayDeque<>();
            if (!stands(start)) {
                throw new AssertionError("the walker cannot stand at " + start + ": below " + voxel(start.below())
                        + ", at " + voxel(start) + ", above " + voxel(start.above()));
            }
            reached.add(start);
            queue.add(start);
            while (!queue.isEmpty()) {
                BlockPos at = queue.poll();
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    for (int dy = -1; dy <= 1; dy++) {
                        BlockPos to = at.relative(side).above(dy);
                        if (reached.contains(to) || !plan.bounds().isInside(to) || !stands(to)) {
                            continue;
                        }
                        if (dy > 0 && !free(at.above(2)) || dy < 0 && !free(to.above(2))) {
                            continue;
                        }
                        reached.add(to);
                        queue.add(to);
                    }
                }
                // Falling: off an edge down to whatever stands below (no further than the pit of a well).
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    BlockPos edge = at.relative(side);
                    if (!free(edge) || !free(edge.above()) || solid(edge.below())) {
                        continue;
                    }
                    BlockPos down = edge.below();
                    for (int i = 0; i < 40 && free(down) && !solid(down.below()); i++) {
                        down = down.below();
                    }
                    if (stands(down) && plan.bounds().isInside(down) && reached.add(down)) {
                        queue.add(down);
                    }
                }
            }
            return reached;
        }
    }
}
