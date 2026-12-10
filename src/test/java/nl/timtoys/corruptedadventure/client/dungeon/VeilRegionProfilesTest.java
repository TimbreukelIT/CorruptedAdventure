package nl.timtoys.corruptedadventure.client.dungeon;

import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.RegionSpec;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonBlueprint;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The regions De Onderkerk (D5) sends are drawn by the client's profiles (D6), at the sights the design names. */
class VeilRegionProfilesTest {
    @Test
    void everyRegionOfTheOnderkerkHasAKnownProfile() {
        DungeonPlan plan = VeilDungeonBlueprint.INSTANCE.embed(SamplePlans.site(), SamplePlans.flat(14), 20261210L);
        for (RegionSpec region : plan.regions()) {
            assertEquals(region.fog(), FogProfiles.of(region.fog()).id(), region.id());
        }
    }

    @Test
    void theMistThickensWithTheDepthAsDesigned() {
        DungeonPlan plan = VeilDungeonBlueprint.INSTANCE.embed(SamplePlans.site(), SamplePlans.flat(14), 20261210L);
        Map<String, Float> density = plan.regions().stream().collect(Collectors.toMap(RegionSpec::id, RegionSpec::density));
        // 31 A3/A4/A8: sight 16 in the culvert and the gatehouse, 10 in the crypt's rooms, 8 at the tower, 4 at the font.
        Map<String, Float> sight = Map.of("duiker", 16.0F, "poorthuis", 16.0F, "onderkerk", 10.0F, "kapittel", 10.0F,
                "knekelhuis", 10.0F, "torenvoet", 8.0F, "bron", 4.0F);
        sight.forEach((id, blocks) -> assertEquals(blocks, FogMath.sight(density.get(id)), 1.0e-3F, id));
    }
}
