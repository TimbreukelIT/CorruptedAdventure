package nl.timtoys.corruptedadventure.entity.warden.motion;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One token of the timeline (instruction) keyframes of the warden clips, the convention shared by the clips, the server
 * specs, the lint and the client (MOTION MB-8, MB-10).
 * <p>
 * A keyframe holds tokens separated by {@code ;} (or new lines); a token is a name with {@code :}-separated arguments:
 * <ul>
 *     <li>{@code contact} — the frame the blow lands; every attack has exactly one, on {@link WardenAttackSpec#activeStart()}
 *     (the first damage tick). The {@code AnimationContactTest} checks it against the spec.</li>
 *     <li>{@code shake:<degrees>:<radius>} — camera shake, at most 2.5 degrees, fading out over {@code radius} blocks.</li>
 *     <li>{@code dust:<count>} — dust at the feet (steps, landings).</li>
 * </ul>
 * Names are lower case; an unknown name is ignored by the client, so a clip may carry markers for later.
 */
public record WardenInstruction(String name, List<String> args) {
    public static final String CONTACT = "contact";
    public static final String SHAKE = "shake";
    public static final String DUST = "dust";

    public WardenInstruction {
        name = name.strip().toLowerCase(Locale.ROOT);
        args = List.copyOf(args);
    }

    /** All tokens of one keyframe, in order; empty tokens are skipped. */
    public static List<WardenInstruction> parseAll(String instructions) {
        List<WardenInstruction> result = new ArrayList<>();
        if (instructions == null) {
            return result;
        }
        // A multi-line Blockbench keyframe is a JSON list; GeckoLib hands it over as "[contact;, shake:1.5:16;]".
        for (String token : instructions.split("[;,\\n]")) {
            String trimmed = token.strip();
            if (trimmed.startsWith("[")) {
                trimmed = trimmed.substring(1).strip();
            }
            if (trimmed.endsWith("]")) {
                trimmed = trimmed.substring(0, trimmed.length() - 1).strip();
            }
            if (trimmed.isEmpty()) {
                continue;
            }
            String[] parts = trimmed.split(":");
            List<String> args = new ArrayList<>();
            for (int i = 1; i < parts.length; i++) {
                args.add(parts[i].strip());
            }
            result.add(new WardenInstruction(parts[0], args));
        }
        return result;
    }

    /** Whether a keyframe holds the {@link #CONTACT} marker. */
    public static boolean hasContact(String instructions) {
        return parseAll(instructions).stream().anyMatch(instruction -> instruction.is(CONTACT));
    }

    public boolean is(String name) {
        return this.name.equals(name);
    }

    /** Argument {@code index} as a number, {@code fallback} when it is missing or no number. */
    public float floatArg(int index, float fallback) {
        if (index < 0 || index >= args.size()) {
            return fallback;
        }
        try {
            return Float.parseFloat(args.get(index));
        } catch (NumberFormatException e) {
            return fallback;
        }
    }
}
