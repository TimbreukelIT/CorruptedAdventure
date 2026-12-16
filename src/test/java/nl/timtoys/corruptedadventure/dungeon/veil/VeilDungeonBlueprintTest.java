package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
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
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilDungeonBlueprintTest {
    /** In the checkout's build/test (the test runs in build/minecraft-junit). */
    private static final Path OUT = checkout().resolve("build/test/dungeon-maps");

    /**
     * Level land, land lower than the court, land between the court and the gully's bed at the culvert, a cliff on the
     * ring 2 bank, a slope rising west.
     */
    private static final Map<String, TerrainProbe> TERRAINS = Map.of(
            "flat", SamplePlans.flat(VeilPlans.LAND),
            "low", SamplePlans.flat(-2),
            "mid", SamplePlans.flat(2),
            "cliff", SamplePlans.probe((x, z) -> x < -48 ? VeilPlans.LAND + 22 : VeilPlans.LAND),
            "slope", SamplePlans.probe((x, z) -> x < -26 ? VeilPlans.LAND + (-26 - x) / 3 : VeilPlans.LAND));

    @Test
    void keepsTheEngineRulesOnEveryLand() {
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            DungeonPlan plan = VeilPlans.plan(terrain.getValue());
            assertEquals(List.of(), PlanChecks.problems(VeilDungeonBlueprint.INSTANCE.graph(), plan), terrain.getKey());
        }
    }

    /**
     * The one step that leads nowhere: the font door runs through the north-east dais of the mist font and leaves its
     * two steps standing in the doorway. Which of the two gives way is an open design point (D5, "Teststop:
     * trappen"); until then it is pinned here, so that it is not forgotten and nothing new hides behind it.
     */
    private static final List<String> OPEN = List.of("JUMP font_platforms at 3, -34, 20: no way off at the top without a"
            + " jump: ahead ARCH/STAIR_TOP at y -32");

    /**
     * Every step still a step once all is built, facing its way, straight, with room over it and a way on and off
     * without a jump: among the cloister's own blocks and the land, not only among the dungeon's roles.
     */
    @Test
    void everyStepStandsOnEveryLand() {
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            DungeonPlan plan = VeilPlans.plan(terrain.getValue());
            assertEquals(OPEN, StairAudit.problems(plan), terrain.getKey() + ", the roles alone");
            assertEquals(OPEN, StairAudit.problems(plan, VeilPlans.around(terrain.getValue())),
                    terrain.getKey() + ", in the cloister and the land");
        }
    }

    /**
     * The culvert's open steps end at the gully's bed, which the temple lays no higher than the land: one past the
     * mouth on land as high as the gully (the bed's next riser), a single step out of a bed level with the forecourt.
     */
    @Test
    void theCulvertsOpenStepsEndAtTheBed() {
        Map<String, BlockPos> tops = Map.of(
                "flat", new BlockPos(VeilDungeonLayout.MOUTH_X, 3, VeilDungeonLayout.MOUTH_Z + 1),
                "mid", new BlockPos(VeilDungeonLayout.MOUTH_X, 1, VeilDungeonLayout.MOUTH_Z - 1),
                "low", new BlockPos(VeilDungeonLayout.MOUTH_X, -1, VeilDungeonLayout.MOUTH_Z - 3));
        for (Map.Entry<String, BlockPos> top : tops.entrySet()) {
            TerrainProbe terrain = TERRAINS.get(top.getKey());
            Culvert culvert = VeilDungeonEmbed.culvert(terrain);
            assertEquals(top.getValue(), new BlockPos(culvert.middleX(), culvert.bed(), culvert.mouthZ()), top.getKey());
            // Its top is the bed's level beyond it, and the portal and the landing's step stay where they are.
            assertEquals(culvert.bed() + 1, VeilDungeonEmbed.bed(terrain, culvert.mouthZ() + 1), top.getKey());
            assertEquals(VeilDungeonLayout.MOUTH_Z - VeilDungeonLayout.CULVERT_OPEN, culvert.portalZ(), top.getKey());
            assertEquals(VeilDungeonLayout.MOUTH_Z - VeilDungeonLayout.CULVERT_STEPS + 1, culvert.lastZ(), top.getKey());
            assertEquals(-2, culvert.step(culvert.portalZ()), top.getKey());
            // The way in begins on a step of the culvert, never above the bed.
            BlockPos mouth = VeilPlans.plan(terrain).marks().get("node.geul");
            assertEquals(new BlockPos(culvert.middleX(), culvert.step(mouth.getZ()) + 1, Math.min(VeilDungeonLayout.MOUTH_Z,
                    culvert.mouthZ())), mouth, top.getKey());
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

    /**
     * The lesson of the culvert (31 A6): one lamp in the bend, in a niche of the landing's wall and so out of the way of
     * feet, its circle (radius 5, the fight's {@code sightCircleRadius}) over the spot where the one brother rises, and
     * in plain sight of whoever comes down the tunnel's steps.
     */
    @Test
    void theCulvertLampTeachesInTheBend() {
        DungeonPlan plan = VeilPlans.plan();
        Map<Long, RoleBuffer> roles = SamplePlans.roles(plan);
        BlockPos lamp = plan.marks().get(VeilDungeonBlueprint.CULVERT_LAMP_MARK);
        assertEquals(VeilDungeonLayout.CULVERT_LAMP, lamp);
        // It thins no room's mist and opens nothing: the lamps that do are the "lamp." marks.
        assertFalse(VeilDungeonBlueprint.CULVERT_LAMP_MARK.startsWith(VeilDungeonSystem.LAMP));
        assertTrue(plan.mechanisms().stream().noneMatch(m -> m.box().isInside(lamp)), "in no mechanism's box");

        EncounterSpec lesson = plan.encounters().stream().filter(e -> e.id().equals("duiker")).findFirst().orElseThrow();
        assertEquals(List.of(VeilDungeonLayout.CULVERT_BROTHER), lesson.spawns());
        BlockPos brother = VeilDungeonLayout.CULVERT_BROTHER;
        assertTrue(Math.hypot(lamp.getX() - brother.getX(), lamp.getZ() - brother.getZ()) <= 5.0, "the brother's spot");
        assertTrue(Math.abs(lamp.getY() - brother.getY()) <= 5, "the brother's level");

        // A niche in the wall: free with the lamp's arch over it, masonry under and behind it, the landing in front.
        BoundingBox landing = VeilDungeonLayout.LANDING;
        assertFalse(landing.isInside(lamp), "the lamp stands in nobody's way");
        assertTrue(landing.isInside(lamp.south()), "the niche opens on the landing");
        assertEquals(Voxel.AIR, SamplePlans.at(plan, roles, lamp.getX(), lamp.getY(), lamp.getZ()));
        assertEquals(Voxel.AIR, SamplePlans.at(plan, roles, lamp.getX(), lamp.getY() + 1, lamp.getZ()));
        assertEquals(Role.ARCH, SamplePlans.at(plan, roles, lamp.getX(), lamp.getY() + 2, lamp.getZ()).role());
        for (BlockPos solid : List.of(lamp.below(), lamp.north(), lamp.east(), lamp.west())) {
            assertEquals(Role.WALL, SamplePlans.at(plan, roles, solid.getX(), solid.getY(), solid.getZ()).role(), solid.toString());
        }

        // Eyes on each of the tunnel's lower steps (the middle of the five across) see the lamp: nothing in between.
        Culvert culvert = (Culvert) plan.elements().stream().filter(e -> e.id().equals("culvert")).findFirst().orElseThrow()
                .module();
        Vec3 flame = Vec3.atCenterOf(lamp);
        for (int z = culvert.lastZ(); z <= culvert.lastZ() + 3; z++) {
            Vec3 eye = new Vec3(culvert.middleX() + 0.5, culvert.step(z) + 1 + 1.62, z + 0.5);
            double length = eye.distanceTo(flame);
            for (double d = 0.0; d < length - 0.6; d += 0.1) {
                Vec3 at = eye.lerp(flame, d / length);
                Voxel v = SamplePlans.at(plan, roles, Mth.floor(at.x), Mth.floor(at.y), Mth.floor(at.z));
                assertEquals(Voxel.AIR, v, "from the step at z " + z + ", at " + at);
            }
        }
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
