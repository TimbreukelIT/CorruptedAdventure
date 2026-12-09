package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/** The state of a running dungeon as chat lines ({@code /ca dungeon state}). */
public final class DungeonInspector {
    private static final String TEXT = "commands.corruptedadventure.dungeon.state.";

    private DungeonInspector() {
    }

    public static List<Component> describe(DungeonInstance dungeon) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable(TEXT + "header", dungeon.id(), dungeon.kind().getSerializedName(),
                dungeon.plan().version(), dungeon.near().size(),
                Component.translatable(TEXT + (dungeon.isActive() ? "active" : "asleep"))));
        lines.add(Component.translatable(TEXT + "permanent", list(dungeon.permanentFlags())));
        lines.add(Component.translatable(TEXT + "transient", list(dungeon.transientFlags())));
        lines.add(Component.translatable(TEXT + "values", dungeon.values().entrySet().stream()
                .map(entry -> entry.getKey() + "=" + String.format(Locale.ROOT, "%.2f", entry.getValue()))
                .collect(Collectors.joining(", "))));
        lines.add(Component.translatable(TEXT + "sections", dungeon.sections().values().stream()
                .map(section -> section.id() + (section.isEntered() ? "*" : "") + (section.isRestoring() ? "~" : "")
                        + " " + section.players().size() + "/" + section.peak())
                .collect(Collectors.joining(", "))));
        lines.add(Component.translatable(TEXT + "lights", dungeon.lights().size()));
        return lines;
    }

    private static String list(Collection<String> values) {
        return values.isEmpty() ? "-" : String.join(", ", values);
    }
}
