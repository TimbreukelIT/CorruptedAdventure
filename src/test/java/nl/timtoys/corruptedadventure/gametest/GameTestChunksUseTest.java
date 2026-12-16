package nl.timtoys.corruptedadventure.gametest;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Guards that GameTests keep their chunks through {@code GameTestChunks} only. A test that forces chunks itself also
 * lets them go, and takes them away under the tests of its batch that still run (2026-12-16: a crumbling floor that
 * never fell in about one run in four). A text check, so it is a safety net, not a proof.
 */
class GameTestChunksUseTest {
    private static final String SOURCES = "src/main/java/nl/timtoys/corruptedadventure/gametest";
    private static final String HELPER = "GameTestChunks.java";

    @Test
    void onlyTheHelperForcesChunks() throws IOException {
        Path root = findSources();
        List<String> violations = new ArrayList<>();
        int checked = 0;
        try (Stream<Path> files = Files.list(root)) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                if (file.getFileName().toString().equals(HELPER)) {
                    continue;
                }
                checked++;
                List<String> lines = Files.readAllLines(file);
                for (int i = 0; i < lines.size(); i++) {
                    String line = lines.get(i).strip();
                    if (!line.startsWith("//") && !line.startsWith("*") && !line.startsWith("/*") && line.contains("setChunkForced(")) {
                        violations.add(file.getFileName() + ":" + (i + 1) + " " + line);
                    }
                }
            }
        }
        assertTrue(checked > 20, "only " + checked + " GameTest sources found under " + root);
        assertTrue(Files.isRegularFile(root.resolve(HELPER)), HELPER + " is gone");
        assertTrue(violations.isEmpty(), "A GameTest forces chunks itself; use GameTestChunks.hold:\n" + String.join("\n", violations));
    }

    /** Unit tests may run from the project or a sub-directory; walk up until the sources are found. */
    private static Path findSources() {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve(SOURCES);
            if (Files.isDirectory(candidate)) {
                return candidate;
            }
        }
        return fail("Could not find " + SOURCES + " from " + Path.of("").toAbsolutePath());
    }
}
