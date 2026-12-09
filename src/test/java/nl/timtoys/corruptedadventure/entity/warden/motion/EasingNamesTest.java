package nl.timtoys.corruptedadventure.entity.warden.motion;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * GeckoLib 4.9.3 turns an unknown easing name silently into {@code linear}, Blockbench's {@code bezier} too (MOTION MB-8),
 * and it ignores the easing of a key that interpolates otherwise ({@code catmullrom}, §5.0). So every {@code easing} and
 * {@code lerp_mode} of every entity clip must be a name of {@code EasingType.EASING_TYPES}, and a key with an easing must
 * interpolate linearly.
 */
class EasingNamesTest {
    private static final String ANIMATIONS = "src/main/resources/assets/corruptedadventure/animations/entity";
    /** The names of GeckoLib 4.9.3 ({@code EasingType}), should its class not load without a game. */
    private static final Set<String> FALLBACK = Set.of("linear", "none", "step", "catmullrom",
            "easeinsine", "easeoutsine", "easeinoutsine", "easeinquad", "easeoutquad", "easeinoutquad",
            "easeincubic", "easeoutcubic", "easeinoutcubic", "easeinquart", "easeoutquart", "easeinoutquart",
            "easeinquint", "easeoutquint", "easeinoutquint", "easeinexpo", "easeoutexpo", "easeinoutexpo",
            "easeincirc", "easeoutcirc", "easeinoutcirc", "easeinback", "easeoutback", "easeinoutback",
            "easeinelastic", "easeoutelastic", "easeinoutelastic", "easeinbounce", "easeoutbounce", "easeinoutbounce");

    @Test
    void everyEasingIsOneGeckoLibKnows() throws IOException {
        Set<String> known = knownNames();
        assertTrue(known.contains("easeinexpo") && known.contains("catmullrom") && !known.contains("bezier"),
                "the easing names: " + known);
        List<String> problems = new ArrayList<>();
        int files = 0;
        try (Stream<Path> paths = Files.list(MotionTestFiles.find(ANIMATIONS))) {
            for (Path file : paths.filter(path -> path.toString().endsWith(".animation.json")).sorted().toList()) {
                files++;
                try (Reader reader = Files.newBufferedReader(file)) {
                    check(file.getFileName().toString(), JsonParser.parseReader(reader), known, problems);
                }
            }
        }
        assertTrue(files >= 4, "only " + files + " animation files");
        assertTrue(problems.isEmpty(), String.join("\n", problems));
    }

    private static void check(String where, JsonElement element, Set<String> known, List<String> problems) {
        if (element.isJsonArray()) {
            for (JsonElement child : element.getAsJsonArray()) {
                check(where, child, known, problems);
            }
            return;
        }
        if (!element.isJsonObject()) {
            return;
        }
        JsonObject object = element.getAsJsonObject();
        String easing = name(object, "easing");
        String lerp = name(object, "lerp_mode");
        if (easing != null && !known.contains(easing)) {
            problems.add(where + ": unknown easing '" + easing + "' (plays as linear)");
        }
        if (lerp != null && !known.contains(lerp)) {
            problems.add(where + ": unknown lerp_mode '" + lerp + "' (plays as linear)");
        }
        if (easing != null && !easing.equals("linear") && lerp != null && !lerp.equals("linear")) {
            problems.add(where + ": easing '" + easing + "' on a '" + lerp + "' key is ignored");
        }
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            check(where + "/" + entry.getKey(), entry.getValue(), known, problems);
        }
    }

    private static String name(JsonObject object, String key) {
        JsonElement value = object.get(key);
        return value != null && value.isJsonPrimitive() ? value.getAsString().toLowerCase(Locale.ROOT) : null;
    }

    private static Set<String> knownNames() {
        try {
            return Set.copyOf(software.bernie.geckolib.animation.EasingType.EASING_TYPES.keySet());
        } catch (Throwable e) {
            return FALLBACK;
        }
    }

    @Test
    void theFallbackMatchesTheJar() {
        Set<String> jar;
        try {
            jar = Set.copyOf(software.bernie.geckolib.animation.EasingType.EASING_TYPES.keySet());
        } catch (Throwable e) {
            return;
        }
        if (!jar.equals(FALLBACK)) {
            fail("GeckoLib's easing names changed; the jar wins: " + jar);
        }
    }
}
