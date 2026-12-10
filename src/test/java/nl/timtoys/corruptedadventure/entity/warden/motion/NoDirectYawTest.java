package nl.timtoys.corruptedadventure.entity.warden.motion;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A warden turns only through {@code SealWarden.turnToYaw}/{@code turnToward} (MOTION MB-2): no code under
 * {@code entity/warden/} sets the yaw, body or head itself. A text check, like {@code ClientIsolationTest}. All four
 * wardens turn through the API since M1–M4 (INT-M), so there is no list of exceptions any more.
 */
class NoDirectYawTest {
    private static final String WARDENS = "src/main/java/nl/timtoys/corruptedadventure/entity/warden";
    private static final Pattern DIRECT = Pattern.compile(
            "setYRot\\(|setYBodyRot\\(|setYHeadRot\\(|\\byBodyRot\\s*=[^=]|\\byHeadRot\\s*=[^=]");
    /** The turning API itself, and the arena, which places a statue (no turn). */
    private static final Set<String> ALLOWED = Set.of("SealWarden.java", "arena/WardenArena.java");

    @Test
    void noWardenSetsTheYawItself() throws IOException {
        Set<String> offenders = offenders();
        assertTrue(offenders.isEmpty(), "Set the yaw through SealWarden.turnToYaw/turnToward: " + offenders);
    }

    private static Set<String> offenders() throws IOException {
        Path root = MotionTestFiles.find(WARDENS);
        Set<String> offenders = new TreeSet<>();
        List<Path> files = new ArrayList<>();
        try (Stream<Path> paths = Files.walk(root)) {
            paths.filter(path -> path.toString().endsWith(".java")).forEach(files::add);
        }
        assertTrue(files.size() > 20, "only " + files.size() + " warden sources");
        for (Path file : files) {
            String relative = root.relativize(file).toString().replace('\\', '/');
            if (relative.startsWith("motion/") || ALLOWED.contains(relative)) {
                continue;
            }
            for (String line : Files.readAllLines(file)) {
                String code = line.strip();
                if (!code.startsWith("//") && !code.startsWith("*") && DIRECT.matcher(code).find()) {
                    offenders.add(relative);
                    break;
                }
            }
        }
        return offenders;
    }
}
