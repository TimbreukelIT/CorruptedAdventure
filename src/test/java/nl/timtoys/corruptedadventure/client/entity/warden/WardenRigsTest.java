package nl.timtoys.corruptedadventure.client.entity.warden;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import nl.timtoys.corruptedadventure.client.entity.warden.ashsworn.AshswornRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.sun.SunWardenRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.unbound.UnboundWardenRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.veil.VeilWardenRenderer;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every bone a warden's rig moves exists in its geo, and every spring chain runs down one line of the tree (each bone
 * the child of the one before), so a renamed bone in Blockbench shows up here and not as a cloth that stops swinging.
 */
class WardenRigsTest {
    private static final String GEO = "src/main/resources/assets/corruptedadventure/geo/entity/";

    @Test
    void theRigsMatchTheirGeos() throws IOException {
        Map<String, WardenRig> rigs = Map.of(
                "the_veil_warden", VeilWardenRenderer.RIG,
                "sun_warden", SunWardenRenderer.RIG,
                "ashsworn", AshswornRenderer.RIG,
                "unbound_warden", UnboundWardenRenderer.RIG);
        List<String> problems = new ArrayList<>();
        for (Map.Entry<String, WardenRig> entry : rigs.entrySet()) {
            Map<String, String> parents = parents(entry.getKey());
            WardenRig rig = entry.getValue();
            check(problems, entry.getKey(), parents, rig.head());
            rig.flinchBones().forEach(bone -> check(problems, entry.getKey(), parents, bone));
            Set<String> chained = new HashSet<>();
            for (SpringChain chain : rig.chains()) {
                for (int i = 0; i < chain.bones().size(); i++) {
                    String bone = chain.bones().get(i);
                    check(problems, entry.getKey(), parents, bone);
                    if (!chained.add(bone)) {
                        problems.add(entry.getKey() + ": " + bone + " is in two chains");
                    }
                    if (i > 0 && !chain.bones().get(i - 1).equals(parents.get(bone))) {
                        problems.add(entry.getKey() + ": " + bone + " is no child of " + chain.bones().get(i - 1));
                    }
                }
                assertTrue(chain.maxDeg() > 0.0F && chain.stiffness() > 0.0F, entry.getKey() + " " + chain.bones());
            }
            assertTrue(rig.headWeight() > 0.0F && rig.headWeight() <= 1.0F, entry.getKey());
            assertTrue(rig.headYawMax() <= 30.0F, entry.getKey() + ": the head turns at most 30 degrees (MOTION 5b)");
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    private static void check(List<String> problems, String geo, Map<String, String> parents, String bone) {
        if (!parents.containsKey(bone)) {
            problems.add(geo + ": no bone " + bone);
        }
    }

    /** Bone name to parent name ("" for none) of {@code geo/entity/<name>.geo.json}. */
    private static Map<String, String> parents(String name) throws IOException {
        Map<String, String> parents = new HashMap<>();
        try (Reader reader = Files.newBufferedReader(root().resolve(GEO + name + ".geo.json"))) {
            JsonElement geometry = JsonParser.parseReader(reader).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0);
            for (JsonElement bone : geometry.getAsJsonObject().getAsJsonArray("bones")) {
                JsonElement parent = bone.getAsJsonObject().get("parent");
                parents.put(bone.getAsJsonObject().get("name").getAsString(), parent == null ? "" : parent.getAsString());
            }
        }
        return parents;
    }

    /** Unit tests may run from the project or a sub-directory; walk up until the sources are found. */
    private static Path root() {
        Path dir = Path.of("").toAbsolutePath();
        while (dir != null && !Files.isDirectory(dir.resolve(GEO))) {
            dir = dir.getParent();
        }
        assertTrue(dir != null, "no " + GEO + " above " + Path.of("").toAbsolutePath());
        return dir;
    }
}
