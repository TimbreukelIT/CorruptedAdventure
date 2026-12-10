package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.dev.PlanMap;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.PlanChecks;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterDesign;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilDungeonBlueprintTest {
    /** In the checkout's build/test (the test runs in build/minecraft-junit). */
    private static final Path OUT = checkout().resolve("build/test/dungeon-maps");

    /** Level land, land lower than the court, a cliff on the ring 2 bank, a slope rising west. */
    private static final Map<String, TerrainProbe> TERRAINS = Map.of(
            "flat", SamplePlans.flat(VeilPlans.LAND),
            "low", SamplePlans.flat(-2),
            "cliff", SamplePlans.probe((x, z) -> x < -48 ? VeilPlans.LAND + 22 : VeilPlans.LAND),
            "slope", SamplePlans.probe((x, z) -> x < -26 ? VeilPlans.LAND + (-26 - x) / 3 : VeilPlans.LAND));

    @Test
    void keepsTheEngineRulesOnEveryLand() {
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            DungeonPlan plan = VeilPlans.plan(terrain.getValue());
            assertEquals(List.of(), PlanChecks.problems(VeilDungeonBlueprint.INSTANCE.graph(), plan), terrain.getKey());
        }
    }

    @Test
    void staysWithinReachAndAboveTheLavaAtTheLowestOrigin() {
        DungeonPlan plan = VeilDungeonBlueprint.INSTANCE.embed(new DungeonSite(WardenKind.VEIL,
                new WardenSite(new BlockPos(300, 40, -700), Direction.NORTH), Map.of()), TERRAINS.get("cliff"), 7L);
        BoundingBox bounds = plan.bounds();
        assertTrue(Math.max(Math.abs(bounds.minX()), bounds.maxX()) <= TempleLayout.MAX_REACH, bounds.toString());
        assertTrue(Math.max(Math.abs(bounds.minZ()), bounds.maxZ()) <= TempleLayout.MAX_REACH, bounds.toString());
        assertTrue(plan.site().world(bounds).minY() >= PlanChecks.LOWEST_WORLD_Y - 8, bounds.toString());
        assertEquals(List.of(), PlanChecks.problems(plan));
    }

    @Test
    void hasFourFightsAMinibossAndTheHearthBeforeTheArena() {
        DungeonPlan plan = VeilPlans.plan();
        List<EncounterSpec> fights = plan.encounters().stream().filter(e -> e.setsFlag() == null).toList();
        List<EncounterSpec> bosses = plan.encounters().stream().filter(e -> e.setsFlag() != null).toList();
        assertEquals(4, fights.size(), fights.toString());
        assertEquals(1, bosses.size());
        assertEquals(VeilDungeonBlueprint.MINIBOSS_DEAD, bosses.get(0).setsFlag());
        assertEquals("veil_lanternbearer", bosses.get(0).roster());
        assertEquals(1, plan.hearths().size());
        assertTrue(plan.hearths().get(0).activate().isInside(plan.marks().get("node.poorthuis")), "the hearth's room");
    }

    @Test
    void theTempleAndTheDungeonAgreeOnTheGates() {
        VeilCloisterDesign design = new VeilCloisterDesign();
        assertTrue(design.layout().gates().stream().anyMatch(g -> g.box().equals(VeilDungeonLayout.VEIL_GATE)),
                "the Veil Gate is an arena gate");
        assertEquals(VeilDungeonLayout.THROWN_OUT, design.layout().exit());
        assertTrue(VeilDungeonLayout.GATEHOUSE.isInside(design.layout().exit()), "thrown out into the gatehouse");
        MechanismSpec veilGate = VeilPlans.plan().mechanisms().stream().filter(m -> m.id().equals("sluierpoort"))
                .findFirst().orElseThrow();
        assertEquals(VeilDungeonLayout.VEIL_GATE, veilGate.box());
        assertEquals("true", veilGate.args().get("arenaGate"));
    }

    @Test
    void writesThePlanMaps() throws IOException {
        for (String terrain : List.of("flat", "cliff", "slope")) {
            DungeonPlan plan = VeilPlans.plan(TERRAINS.get(terrain));
            List<Path> files = PlanMap.writeAll(plan, VeilDungeonBlueprint.INSTANCE.graph(), "veil-" + terrain, OUT);
            for (Path file : files) {
                assertTrue(Files.size(file) > 0, file.toString());
            }
        }
    }

    private static Path checkout() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/java"))) {
            dir = dir.getParent();
        }
        return dir == null ? Path.of("").toAbsolutePath() : dir;
    }
}
