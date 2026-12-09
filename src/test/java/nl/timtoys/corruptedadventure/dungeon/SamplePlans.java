package nl.timtoys.corruptedadventure.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonBuilder;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.sample.SampleBlueprint;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.HashMap;
import java.util.Map;
import java.util.function.IntBinaryOperator;

/** The engine's sample dungeon without a world, on made-up terrain, for the dungeon unit tests. */
public final class SamplePlans {
    /** A temple facing east, off the origin, so local and world coordinates differ in every way. */
    public static final WardenSite SITE = new WardenSite(new BlockPos(1203, 71, -797), Direction.EAST);

    private SamplePlans() {
    }

    /** Level ground {@code y} above the temple's floor, dry. */
    public static TerrainProbe flat(int y) {
        return probe((x, z) -> y);
    }

    /** Dry ground at the given height (plan-local). */
    public static TerrainProbe probe(IntBinaryOperator surface) {
        return new TerrainProbe() {
            @Override
            public int surface(int x, int z) {
                return surface.applyAsInt(x, z);
            }

            @Override
            public int floor(int x, int z) {
                return surface.applyAsInt(x, z);
            }
        };
    }

    public static DungeonSite site() {
        return new DungeonSite(WardenKind.VEIL, SITE, Map.of());
    }

    public static DungeonPlan sample(TerrainProbe terrain, long seed) {
        return SampleBlueprint.INSTANCE.embed(site(), terrain, seed);
    }

    public static DungeonPlan sample() {
        return sample(flat(0), 1234L);
    }

    /** The roles of every world chunk the plan touches, by chunk. */
    public static Map<Long, RoleBuffer> roles(DungeonPlan plan) {
        Map<Long, RoleBuffer> roles = new HashMap<>();
        BoundingBox world = plan.site().world(plan.bounds());
        for (int cx = SectionPos.blockToSectionCoord(world.minX()); cx <= SectionPos.blockToSectionCoord(world.maxX()); cx++) {
            for (int cz = SectionPos.blockToSectionCoord(world.minZ()); cz <= SectionPos.blockToSectionCoord(world.maxZ()); cz++) {
                RoleBuffer buffer = DungeonBuilder.roles(plan, new ChunkPos(cx, cz));
                if (buffer != null) {
                    roles.put(ChunkPos.asLong(cx, cz), buffer);
                }
            }
        }
        return roles;
    }

    /** The role at a plan-local position, as the chunk that writes it has it. */
    public static Voxel at(DungeonPlan plan, Map<Long, RoleBuffer> roles, int x, int y, int z) {
        BlockPos world = plan.site().world(x, y, z);
        RoleBuffer buffer = roles.get(ChunkPos.asLong(SectionPos.blockToSectionCoord(world.getX()),
                SectionPos.blockToSectionCoord(world.getZ())));
        return buffer == null ? Voxel.KEEP : buffer.get(x, y, z);
    }
}
