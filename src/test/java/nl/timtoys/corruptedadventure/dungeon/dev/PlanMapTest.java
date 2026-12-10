package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanMapTest {
    /** In the checkout's build/test (the test runs in build/minecraft-junit). */
    private static final Path OUT = checkout().resolve("build/test/dungeon-maps");
    private static final long SEED = 20260930L;
    private final DungeonPlan plan = DevPlans.sample(SEED);

    @Test
    void floorsAreTheLayersUnderTheNodes() {
        // D1's sample: the entry stands at 0, the antechamber, hall and spiral top at -24, the gate room at -39.
        assertEquals(List.of(-40, -25, -1), PlanMap.floors(plan));
    }

    @Test
    void aPlanIsLocalWhereverItsSiteStands() {
        // The same plan hung from a turned site elsewhere: maps and floors stay local, only the world floors move.
        DungeonPlan moved = DevPlans.anchored(plan, new WardenSite(new BlockPos(100, 70, -50), Direction.EAST));
        assertEquals(PlanMap.floors(plan), PlanMap.floors(moved));
        assertEquals(List.of(30, 45, 69), PlanMap.worldFloors(moved));
        assertEquals(List.of(-40, -25, -1), PlanMap.worldFloors(plan), "the sample's own site stands at y 0");
        // Other world chunks cut the plan elsewhere: the engine's passes give the same roles all the same.
        assertEquals(PlanMap.ascii(plan, -25), PlanMap.ascii(moved, -25));
        BufferedImage here = PlanMap.floor(plan, -25, PlanMap.Style.FULL);
        BufferedImage there = PlanMap.floor(moved, -25, PlanMap.Style.FULL);
        for (int y = 0; y < here.getHeight(); y++) {
            for (int x = 0; x < here.getWidth(); x++) {
                assertEquals(here.getRGB(x, y), there.getRGB(x, y), "pixel " + x + " " + y);
            }
        }
    }

    @Test
    void pixelsHaveTheColourOfTheirRole() {
        BufferedImage hall = PlanMap.floor(plan, -25, PlanMap.Style.PLAIN);
        BoundingBox bounds = plan.bounds();
        assertEquals(bounds.getXSpan(), hall.getWidth());
        assertEquals(bounds.getZSpan(), hall.getHeight());
        assertEquals(PlanMap.walkable(Role.FLOOR), rgb(hall, -28, 45), "open floor of the hall");
        assertEquals(PlanMap.colour(Role.PILLAR), rgb(hall, -26, 39), "a pillar in the hall's north wall");
        assertEquals(PlanMap.colour(Role.WALL), rgb(hall, -33, 39), "the hall's west wall");
        assertEquals(PlanMap.colour(Role.SHELL), rgb(hall, -34, 39), "the engine's rock shell round it");
        assertEquals(PlanMap.ROCK, rgb(hall, -40, 57), "untouched rock beyond");
        assertEquals(PlanMap.colour(Role.MECHANISM), rgb(hall, -6, 48), "the shortcut's gate");
        assertEquals(PlanMap.VOID, rgb(hall, -41, 45), "the spiral's open well");

        BufferedImage gate = PlanMap.floor(plan, -40, PlanMap.Style.PLAIN);
        assertEquals(PlanMap.colour(Role.STAIR), rgb(gate, -44, 45), "a step of the spiral at the gate room's floor");
        assertEquals(PlanMap.colour(Role.MECHANISM), rgb(gate, -40, 61), "the grille before the gate room");
        assertEquals(PlanMap.walkable(Role.FLOOR), rgb(gate, -41, 63), "open floor of the gate room");
    }

    @Test
    void asciiHasALinePerZAndALegend() {
        BoundingBox bounds = plan.bounds();
        String[] lines = PlanMap.ascii(plan, -1).split("\n", -1);
        for (int z = 0; z < bounds.getZSpan(); z++) {
            assertEquals(bounds.getXSpan(), lines[z].length(), "line " + z);
        }
        assertEquals("", lines[bounds.getZSpan()]);
        assertEquals('1', charAt(lines, 30, 45), "the entry node's mark");
        assertEquals('#', charAt(lines, 27, 42), "the entry stair's wall");
        assertEquals('%', charAt(lines, 31, 45), "the shell round the stair");
        assertEquals(' ', charAt(lines, 33, 45), "rock");
        String legend = String.join("\n", List.of(lines).subList(bounds.getZSpan() + 1, lines.length));
        assertTrue(legend.contains("#  wall"), legend);
        assertTrue(legend.contains("1  node entry"), legend);
    }

    @Test
    void writesEveryFloorAndTheGraphInSeconds() throws IOException {
        long start = System.nanoTime();
        List<Path> files = PlanMap.writeAll(plan, DevPlans.sampleBlueprint().graph(), "sample-" + SEED, OUT);
        double seconds = (System.nanoTime() - start) / 1e9;
        assertEquals(3 * 2 + 1, files.size(), files.toString());
        for (Path file : files) {
            assertTrue(Files.size(file) > 0, file.toString());
        }
        assertTrue(files.contains(OUT.resolve("sample-" + SEED + "-y-25.png")), files.toString());
        assertTrue(seconds < 5.0, "took " + seconds + " s");
    }

    private static Path checkout() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve("src/main/java"))) {
            dir = dir.getParent();
        }
        return dir == null ? Path.of("").toAbsolutePath() : dir;
    }

    private int rgb(BufferedImage image, int x, int z) {
        return image.getRGB(x - plan.bounds().minX(), z - plan.bounds().minZ()) & 0xFFFFFF;
    }

    private char charAt(String[] lines, int x, int z) {
        return lines[z - plan.bounds().minZ()].charAt(x - plan.bounds().minX());
    }
}
