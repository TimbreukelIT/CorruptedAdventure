package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.dev.PlanMap;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.gen.StairAudit;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.PlanChecks;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.runtime.anim.Motion;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.LanternBearerRoster;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.VeilBrotherRoster;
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
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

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

    /** Every step still a step once all is built, facing its way, straight, with room over it and no full block to climb. */
    @Test
    void everyStepStandsOnEveryLand() {
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            assertEquals(List.of(), StairAudit.problems(VeilPlans.plan(terrain.getValue())), terrain.getKey());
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
    void theEncountersAndGatesNameWhatTheOtherStreamsKnow() {
        DungeonPlan plan = VeilPlans.plan();
        Map<String, EncounterSpec> fights = plan.encounters().stream()
                .collect(Collectors.toMap(EncounterSpec::id, Function.identity()));
        Set<String> rosters = Set.of(VeilBrotherRoster.ID, VeilBrotherRoster.STATUE_ID, LanternBearerRoster.ID);
        fights.values().forEach(e -> assertTrue(rosters.contains(e.roster()), e.id() + ": " + e.roster()));
        // D8: the miniboss once per world, the statue in the tower's niche, the crypt's 2 + 2 (a wave = its spawn points).
        assertTrue(fights.get("kapittel").once());
        assertEquals(LanternBearerRoster.ID, fights.get("kapittel").roster());
        assertEquals(VeilBrotherRoster.STATUE_ID, fights.get("torenvoet").roster());
        assertEquals(List.of(VeilDungeonLayout.TOWER_NICHE), fights.get("torenvoet").spawns());
        assertEquals(2, fights.get("onderkerk").spawns().size());
        assertEquals(2, fights.get("onderkerk").waves());
        // Every gate that moves has a motion the displays (D4b) can play.
        for (String gate : List.of("valhek", "kapitteldeur", "mistpoort", "sluierpoort")) {
            MechanismSpec spec = plan.mechanisms().stream().filter(m -> m.id().equals(gate)).findFirst().orElseThrow();
            assertTrue(Motion.parse(spec.args().getOrDefault("anim", "")).isPresent(), gate + ": " + spec.args());
        }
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

    /** Every lamp thins the mist of the room it hangs in (the system counts the lamp marks inside a region's box). */
    @Test
    void everyLampLiesInTheMistOfItsRoom() {
        DungeonPlan plan = VeilPlans.plan();
        Map<String, String> rooms = Map.of("lamp.crypt_", "onderkerk", "lamp.middle", "onderkerk", "lamp.chapter_", "kapittel");
        plan.marks().forEach((mark, pos) -> {
            if (!mark.startsWith("lamp.")) {
                return;
            }
            String room = rooms.entrySet().stream().filter(e -> mark.startsWith(e.getKey())).map(Map.Entry::getValue)
                    .findFirst().orElseThrow(() -> new AssertionError("no room for " + mark));
            List<String> inside = plan.regions().stream().filter(r -> r.box().isInside(pos)).map(r -> r.id()).toList();
            assertEquals(List.of(room), inside, mark + " at " + pos);
        });
        assertEquals(2, VeilDungeonLayout.CHAPTER_LAMPS.size());
    }

    /** Nothing of higher priority (the Veil Gate's cut through the buttress) takes a tread, its bed or its walls. */
    @Test
    void theBankStairKeepsEveryTreadAndWall() {
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            DungeonPlan plan = VeilPlans.plan(terrain.getValue());
            BankStair bank = (BankStair) plan.elements().stream().filter(e -> e.id().equals("bank_stair")).findFirst()
                    .orElseThrow().module();
            Map<Long, RoleBuffer> roles = SamplePlans.roles(plan);
            for (int i = 0; i < bank.length(); i++) {
                int x = bank.x(i);
                int feet = bank.feet()[i];
                int wallTop = Math.max(Math.min(bank.ground()[i] - 1, feet + 2), feet);
                for (int across = -BankStair.HALF - BankStair.WALL; across <= BankStair.HALF + BankStair.WALL; across++) {
                    int z = bank.z() + across;
                    String at = terrain.getKey() + " step " + i + " at " + x + ", " + z;
                    if (Math.abs(across) > BankStair.HALF) {
                        for (int y = feet - 1; y <= wallTop; y++) {
                            assertEquals(Role.WALL, SamplePlans.at(plan, roles, x, y, z).role(), at + ", y " + y);
                        }
                        continue;
                    }
                    assertEquals(Role.STAIR, SamplePlans.at(plan, roles, x, feet - 2, z).role(), at + ": its bed");
                    Role tread = SamplePlans.at(plan, roles, x, feet - 1, z).role();
                    assertTrue(tread == Role.STAIR || tread == Role.FLOOR, at + ": " + tread);
                    assertTrue(SamplePlans.at(plan, roles, x, feet, z).role().open(), at + ": no room for the feet");
                    assertTrue(SamplePlans.at(plan, roles, x, feet + 1, z).role().open(), at + ": no room for the head");
                }
            }
        }
    }

    /** The cloister's site finder checks ring 2 at {@code ARCH_NEAREST_X}: the arch never stands nearer the Veil Gate. */
    @Test
    void theArchNeverStandsNearerThanTheSiteFinderAssumes() {
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            BlockPos arch = VeilPlans.plan(terrain.getValue()).marks().get("node.uitgang");
            assertTrue(arch.getX() <= VeilDungeonLayout.ARCH_NEAREST_X, terrain.getKey() + ": " + arch.toShortString());
        }
        // Land lower than the court: the shortest stair, the arch right behind it.
        assertEquals(VeilDungeonLayout.ARCH_NEAREST_X, VeilPlans.plan(TERRAINS.get("low")).marks().get("node.uitgang").getX());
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
