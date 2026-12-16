package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.sample.SampleBlueprint;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The dungeons the dev tools can show by name: {@code sample}, or a warden kind with a blueprint in this world. */
public final class DevPlans {
    public static final String SAMPLE = "sample";
    /** Every stair module side by side ({@link StairShowcase}). */
    public static final String STAIRS = "stairs";
    /** The kind the sample hangs under (as D1's {@code devSample} does by default). */
    static final WardenKind SAMPLE_KIND = WardenKind.VEIL;
    /** Level ground at the temple's floor: the sample's terrain in the maps and the studio. */
    private static final TerrainProbe FLAT = new TerrainProbe() {
        @Override
        public int surface(int x, int z) {
            return 0;
        }

        @Override
        public int floor(int x, int z) {
            return 0;
        }
    };

    /** One dungeon to draw: its plan in this world, its blueprint (graph and style), and a file name ({@code <target>-<seed>}). */
    public record Target(String name, DungeonPlan plan, DungeonBlueprint blueprint) {
        public MissionGraph graph() {
            return blueprint.graph();
        }
    }

    private DevPlans() {
    }

    public static List<String> names() {
        List<String> names = new ArrayList<>();
        names.add(SAMPLE);
        names.add(STAIRS);
        for (WardenKind kind : WardenKind.values()) {
            names.add(kind.getSerializedName());
        }
        return names;
    }

    /** {@code sample} or a kind's name (its own blueprint, or the sample through {@code [dungeons] devSample}), with the plan of this overworld's seed. */
    public static Target resolve(String target, ServerLevel overworld) {
        long seed = overworld.getSeed();
        if (SAMPLE.equals(target)) {
            return new Target(SAMPLE + "-" + seed, sample(seed), sampleBlueprint());
        }
        if (STAIRS.equals(target)) {
            return new Target(STAIRS, stairs(), StairShowcase.INSTANCE);
        }
        WardenKind kind = WardenKind.byName(target);
        DungeonBlueprint blueprint = DungeonPlans.blueprint(kind)
                .orElseThrow(() -> new IllegalArgumentException("No dungeon blueprint for " + target));
        DungeonPlan plan = DungeonPlans.plan(kind, overworld)
                .orElseThrow(() -> new IllegalArgumentException("No dungeon plan for " + target + " in this world"));
        return new Target(target + "-" + seed, plan, blueprint);
    }

    /** The sample at its temple's ports, the temple facing south at the origin, on level ground. */
    public static DungeonPlan sample(long seed) {
        return sampleBlueprint().embed(new DungeonSite(SAMPLE_KIND, new WardenSite(BlockPos.ZERO, Direction.SOUTH),
                SAMPLE_KIND.temple().ports()), FLAT, seed);
    }

    /** The stair showcase, facing south at the origin. */
    public static DungeonPlan stairs() {
        return StairShowcase.INSTANCE.embed(new DungeonSite(SAMPLE_KIND, new WardenSite(BlockPos.ZERO, Direction.SOUTH),
                Map.of()), FLAT, 0L);
    }

    static DungeonBlueprint sampleBlueprint() {
        return SampleBlueprint.INSTANCE;
    }

    /** The same plan hung from another site: everything stays local, only where it stands in the world moves. */
    public static DungeonPlan anchored(DungeonPlan plan, WardenSite site) {
        return new DungeonPlan(plan.version(), plan.kind(), site, plan.bounds(), plan.elements(), plan.sections(),
                plan.mechanisms(), plan.encounters(), plan.regions(), plan.hearths(), plan.protect(), plan.catchVolumes(),
                plan.marks());
    }
}
