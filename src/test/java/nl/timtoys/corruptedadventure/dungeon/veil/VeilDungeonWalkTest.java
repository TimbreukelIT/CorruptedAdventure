package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterDesign;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Walks De Onderkerk on its roles with the cloister round it, gate by gate. */
class VeilDungeonWalkTest {
    private static final TerrainProbe LAND = SamplePlans.flat(VeilPlans.LAND);
    private static final Set<String> NONE = Set.of();
    private static final Set<String> KEYS = Set.of("kapitteldeur", "mistpoort");
    private static final Set<String> ALL = Set.of("kapitteldeur", "mistpoort", "valhek", "sluierpoort");

    private final DungeonPlan plan = VeilPlans.plan(LAND);

    private BlockPos mark(String name) {
        return plan.marks().get(name);
    }

    private Set<BlockPos> walk(Set<String> open, String from) {
        return new VeilPlans.World(plan, LAND, open).walk(mark(from));
    }

    @Test
    void fromTheGullyDownTheCulvertIntoTheCrypt() {
        Set<BlockPos> reached = walk(NONE, "node.geul");
        assertTrue(reached.contains(mark("node.duiker")), "the landing");
        assertTrue(reached.contains(mark("node.onderkerk")), "the crypt");
        assertTrue(reached.contains(mark("node.knekelhuis")), "the ossuary, open from the start");
        assertTrue(reached.contains(VeilDungeonLayout.PEEPHOLE), "the peephole over the font");
    }

    @Test
    void theChapterDoorAndTheMistGateHoldTheWay() {
        Set<BlockPos> reached = walk(NONE, "node.geul");
        assertFalse(reached.contains(mark("node.kapittel")), "the chapter house behind its door");
        assertFalse(reached.contains(mark("node.bron")), "the font behind the mist gate");
        assertFalse(reached.contains(mark("node.poorthuis")), "the gatehouse behind the portcullis");
        Set<BlockPos> chapter = walk(Set.of("kapitteldeur"), "node.geul");
        assertTrue(chapter.contains(mark("node.kapittel")), "the chapter house once two lamps burn");
        assertFalse(chapter.contains(mark("node.bron")), "but not yet the font");
    }

    @Test
    void downThroughTheFontAndUpTheTowerToTheGatehouseAndTheArena() {
        Set<BlockPos> reached = walk(KEYS, "node.geul");
        assertTrue(reached.contains(mark("node.bron")), "the font");
        assertTrue(reached.contains(mark("node.torenvoet")), "the statue's niche in the tower's foot");
        assertTrue(reached.contains(mark("node.poorthuis")), "the gatehouse");
        assertTrue(reached.contains(VeilDungeonLayout.RESPAWN), "the hearth's respawn");
        assertTrue(reached.contains(mark("node.arena")), "the arena through the inner gate");
        assertTrue(reached.contains(VeilCloisterDesign.THROWN_OUT), "where the arena throws its fighters out");
        assertTrue(reached.contains(mark("glimpse")), "up the narrow stair to the tower window");
        assertFalse(reached.contains(mark("node.uitgang")), "not out before the fight is won");
    }

    @Test
    void thePortcullisOpensTheLoopBackToTheGully() {
        Set<BlockPos> shut = walk(NONE, "node.poorthuis");
        assertFalse(shut.contains(mark("node.voorpoort")), "the forecourt behind the shut portcullis");
        Set<BlockPos> open = walk(Set.of("valhek"), "node.poorthuis");
        assertTrue(open.contains(mark("node.voorpoort")), "the forecourt");
        assertTrue(open.contains(mark("node.geul")), "the gully");
    }

    @Test
    void theVeilGateLetsOutUpTheBank() {
        assertFalse(walk(NONE, "node.arena").contains(mark("node.uitgang")), "shut until the fight is won");
        Set<BlockPos> out = walk(ALL, "node.arena");
        assertTrue(out.contains(mark("bank.top")), "the top of the bank stair");
        assertTrue(out.contains(mark("node.uitgang")), "under the arch on the ridge");
        assertTrue(out.contains(mark("exit")), "down its far side into ring 2");
    }
}
