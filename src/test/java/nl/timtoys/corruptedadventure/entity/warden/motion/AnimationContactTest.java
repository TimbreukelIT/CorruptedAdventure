package nl.timtoys.corruptedadventure.entity.warden.motion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornMotion;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWardenMotion;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilWardenMotion;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundAnimations;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWardenMotion;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Keeps the clips (exported from Blockbench) and the server's attack specs together (MOTION MB-8): every attack clip
 * exists, is {@code length} ticks long and has exactly one {@code contact} marker on its first damage tick (± half a
 * tick), and the lock lies at least 6 ticks before it. Per warden also: no two controllers key the same channel of a
 * bone (the last one would win, MB-8; GeckoLib applies rotation, position and scale of a bone separately, so an overlay
 * may spin a bone the body scales).
 */
class AnimationContactTest {
    private static final String ANIMATIONS = "src/main/resources/assets/corruptedadventure/animations/entity/";
    private static final String FIXTURE = "src/test/resources/motion/contact_fixture.animation.json";

    /**
     * One warden: its animation file, the prefix of the clip names in it, its attack specs, and per controller the clips
     * it plays.
     */
    record WardenClips(String file, String prefix, List<WardenAttackSpec> specs, Map<String, List<String>> controllers) {
    }

    /** M1–M4 add their warden here, one entry each, with the specs of their attacks. */
    static final List<WardenClips> WARDENS = List.of(
            new WardenClips("sun_warden.animation.json", "", SunWardenMotion.SPECS, Map.of(
                    "ambient", SunWardenMotion.AMBIENT_CLIPS,
                    "guard", SunWardenMotion.GUARD_CLIPS,
                    "body", SunWardenMotion.BODY_CLIPS)),
            new WardenClips("the_veil_warden.animation.json", "animation.the_veil_warden.", VeilWardenMotion.SPECS,
                    Map.of("body", VeilWardenMotion.BODY_CLIPS)),
            new WardenClips("unbound_warden.animation.json", UnboundAnimations.PREFIX, UnboundWardenMotion.SPECS, Map.of(
                    "react", UnboundWardenMotion.REACT_CLIPS,
                    "body", UnboundWardenMotion.BODY_CLIPS)),
            new WardenClips("ashsworn.animation.json", "animation.ashsworn.", AshswornMotion.SPECS, Map.of(
                    "cloak", AshswornMotion.CLOAK_CLIPS,
                    "hatch", AshswornMotion.HATCH_CLIPS,
                    "body", AshswornMotion.BODY_CLIPS)));

    @Test
    void everyAttackClipMatchesItsSpec() throws IOException {
        List<String> problems = new ArrayList<>();
        for (WardenClips warden : WARDENS) {
            JsonObject animations = animations(ANIMATIONS + warden.file());
            for (WardenAttackSpec spec : warden.specs()) {
                for (String problem : problems(animations, warden.prefix(), spec)) {
                    problems.add(warden.file() + " " + spec.clip() + ": " + problem);
                }
            }
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void noTwoControllersKeyTheSameBone() throws IOException {
        List<String> problems = new ArrayList<>();
        for (WardenClips warden : WARDENS) {
            problems.addAll(overlaps(animations(ANIMATIONS + warden.file()), warden.prefix(), warden.controllers()));
        }
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    @Test
    void theCheckFindsTheMarkerTheLengthAndTheLock() throws IOException {
        JsonObject fixture = animations(FIXTURE);
        String prefix = "animation.fixture.";
        assertEquals(List.of(), problems(fixture, prefix, WardenAttackSpec.of("attack", 24, 12, 20)));
        assertEquals(1, problems(fixture, prefix, WardenAttackSpec.of("attack", 24, 14, 20)).size(), "marker off");
        assertEquals(1, problems(fixture, prefix, WardenAttackSpec.of("attack", 30, 12, 20)).size(), "length");
        assertEquals(1, problems(fixture, prefix, WardenAttackSpec.of("attack", 24, 12, 20).lock(8)).size(), "lock");
        assertEquals(1, problems(fixture, prefix, WardenAttackSpec.of("no_marker", 24, 12, 20)).size(), "no marker");
        assertEquals(1, problems(fixture, prefix, WardenAttackSpec.of("gone", 24, 12, 20)).size(), "no clip");
        assertEquals(List.of(), overlaps(fixture, prefix, Map.of("body", List.of("attack"), "hatch", List.of("hatch"))));
        assertEquals(1, overlaps(fixture, prefix, Map.of("body", List.of("attack"), "react", List.of("no_marker"))).size());
    }

    static List<String> problems(JsonObject animations, String prefix, WardenAttackSpec spec) {
        List<String> problems = new ArrayList<>();
        JsonObject clip = animations.getAsJsonObject(prefix + spec.clip());
        if (clip == null) {
            problems.add("no clip " + prefix + spec.clip());
            return problems;
        }
        double seconds = clip.has("animation_length") ? clip.get("animation_length").getAsDouble() : -1.0;
        if (Math.round(seconds * 20.0) != spec.length()) {
            problems.add("length " + seconds * 20.0 + " ticks, the spec says " + spec.length());
        }
        List<Double> contacts = new ArrayList<>();
        JsonObject timeline = clip.getAsJsonObject("timeline");
        if (timeline != null) {
            for (Map.Entry<String, JsonElement> entry : timeline.entrySet()) {
                if (WardenInstruction.hasContact(instructions(entry.getValue()))) {
                    contacts.add(Double.parseDouble(entry.getKey()) * 20.0);
                }
            }
        }
        if (contacts.size() != 1) {
            problems.add(contacts.size() + " contact markers, needs exactly 1");
        } else if (Math.abs(contacts.getFirst() - spec.activeStart()) > 0.5) {
            problems.add("contact on tick " + contacts.getFirst() + ", the first damage tick is " + spec.activeStart());
        }
        if (spec.lockTick() > spec.activeStart() - 6) {
            problems.add("lock " + spec.lockTick() + " less than 6 ticks before the blow " + spec.activeStart());
        }
        return problems;
    }

    static List<String> overlaps(JsonObject animations, String prefix, Map<String, List<String>> controllers) {
        Map<String, String> owner = new HashMap<>();
        Set<String> problems = new TreeSet<>();
        for (Map.Entry<String, List<String>> controller : controllers.entrySet()) {
            Set<String> channels = new TreeSet<>();
            for (String name : controller.getValue()) {
                JsonObject clip = animations.getAsJsonObject(prefix + name);
                if (clip != null && clip.has("bones")) {
                    for (Map.Entry<String, JsonElement> bone : clip.getAsJsonObject("bones").entrySet()) {
                        for (String channel : bone.getValue().getAsJsonObject().keySet()) {
                            channels.add(bone.getKey() + "." + channel);
                        }
                    }
                }
            }
            for (String channel : channels) {
                String other = owner.putIfAbsent(channel, controller.getKey());
                if (other != null && !other.equals(controller.getKey())) {
                    problems.add("bone channel " + channel + " keyed by both " + other + " and " + controller.getKey());
                }
            }
        }
        return new ArrayList<>(problems);
    }

    private static String instructions(JsonElement value) {
        if (value.isJsonArray()) {
            StringBuilder joined = new StringBuilder();
            value.getAsJsonArray().forEach(line -> joined.append(line.getAsString()).append(';'));
            return joined.toString();
        }
        return value.getAsString();
    }

    private static JsonObject animations(String relative) throws IOException {
        try (Reader reader = Files.newBufferedReader(MotionTestFiles.find(relative))) {
            return JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations");
        }
    }
}
