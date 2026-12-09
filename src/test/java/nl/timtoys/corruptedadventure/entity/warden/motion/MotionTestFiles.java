package nl.timtoys.corruptedadventure.entity.warden.motion;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.fail;

/** Unit tests may run from the project or a sub-directory; walks up until {@code relative} is found. */
final class MotionTestFiles {
    private MotionTestFiles() {
    }

    static Path find(String relative) {
        for (Path dir = Path.of("").toAbsolutePath(); dir != null; dir = dir.getParent()) {
            Path candidate = dir.resolve(relative);
            if (Files.exists(candidate)) {
                return candidate;
            }
        }
        return fail("Could not find " + relative + " from " + Path.of("").toAbsolutePath());
    }
}
