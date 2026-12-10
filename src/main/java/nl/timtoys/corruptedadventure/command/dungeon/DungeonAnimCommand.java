package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanisms;
import nl.timtoys.corruptedadventure.dungeon.runtime.anim.Motion;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * {@code /ca dungeon anim <dungeon> <mechanism> open|close [motion]} (D4b, dev): moves a swap mechanism with its own
 * {@code anim} or the given one ({@code slide:0,5,0:40}, {@code dissolve:30}, {@code sink:6:30}), without touching the
 * flags, so a permanent gate can be shown closing too. The flags win again at the next reload; a reset does not, as it
 * applies only what changed against what the dungeon applied itself.
 */
final class DungeonAnimCommand {
    private static final String TEXT = "commands.corruptedadventure.dungeon.anim.";

    private DungeonAnimCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("anim")
                .then(DungeonStateCommand.dungeon().then(Commands.argument("mechanism", StringArgumentType.word())
                        .suggests((context, builder) -> {
                            DungeonInstance dungeon = Dungeons.of(context.getSource().getServer().overworld())
                                    .find(StringArgumentType.getString(context, "dungeon"));
                            return SharedSuggestionProvider.suggest(dungeon == null ? Stream.<String>empty()
                                    : dungeon.plan().mechanisms().stream().filter(spec -> spec.type().equals("swap"))
                                    .map(MechanismSpec::id), builder);
                        })
                        .then(direction("open", true))
                        .then(direction("close", false)))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> direction(String name, boolean open) {
        return Commands.literal(name)
                .executes(context -> play(context, open, null))
                .then(Commands.argument("motion", StringArgumentType.greedyString())
                        .executes(context -> play(context, open, StringArgumentType.getString(context, "motion"))));
    }

    private static int play(CommandContext<CommandSourceStack> context, boolean open, @Nullable String motion)
            throws CommandSyntaxException {
        DungeonInstance dungeon = DungeonStateCommand.dungeon(context);
        String id = StringArgumentType.getString(context, "mechanism");
        MechanismSpec spec = dungeon.mechanism(id);
        if (spec == null || !spec.type().equals("swap")) {
            context.getSource().sendFailure(Component.translatable(TEXT + "no_swap", dungeon.id(), id));
            return 0;
        }
        String anim = motion != null ? motion : spec.args().get("anim");
        if (anim == null || Motion.parse(anim).isEmpty()) {
            context.getSource().sendFailure(Component.translatable(TEXT + "bad_motion", anim == null ? "-" : anim));
            return 0;
        }
        Map<String, String> args = new HashMap<>(spec.args());
        args.put("anim", anim);
        MechanismSpec moved = new MechanismSpec(spec.id(), spec.type(), spec.section(), spec.box(), spec.facing(),
                spec.opensWhen(), spec.permanent(), args);
        Mechanisms.of(spec.type()).orElseThrow().apply(dungeon.level(), dungeon.plan(), moved, open, false);
        context.getSource().sendSuccess(() -> Component.translatable(TEXT + (open ? "open" : "close"), dungeon.id(), id, anim),
                true);
        return 1;
    }
}
