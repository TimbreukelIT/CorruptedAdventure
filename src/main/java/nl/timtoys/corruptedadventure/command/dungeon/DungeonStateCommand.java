package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInspector;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonInstance;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.Hearths;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.Arrays;
import java.util.stream.Stream;

/**
 * {@code /ca dungeon state [dungeon]}, {@code flag <dungeon> <flag> on|off [permanent]}, {@code reset <dungeon>
 * [section]} and {@code hearth <dungeon> [hearth]} (makes it your checkpoint and takes you there): the runtime (D4). A
 * dungeon is named by its id; a natural one by its warden kind.
 */
final class DungeonStateCommand {
    private static final String TEXT = "commands.corruptedadventure.dungeon.";
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(
            id -> Component.translatable(TEXT + "unknown", id));

    private DungeonStateCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("state")
                .executes(DungeonStateCommand::stateHere)
                .then(dungeon().executes(context -> state(context, dungeon(context)))));
        root.then(Commands.literal("flag").then(dungeon().then(Commands.argument("flag", StringArgumentType.string())
                .then(Commands.literal("on")
                        .executes(context -> flag(context, true, false))
                        .then(Commands.argument("permanent", BoolArgumentType.bool())
                                .executes(context -> flag(context, true, BoolArgumentType.getBool(context, "permanent")))))
                .then(Commands.literal("off").executes(context -> flag(context, false, false))))));
        root.then(Commands.literal("reset").then(dungeon()
                .executes(DungeonStateCommand::resetAll)
                .then(Commands.argument("section", StringArgumentType.word()).executes(DungeonStateCommand::resetSection))));
        root.then(Commands.literal("hearth").then(dungeon()
                .executes(context -> hearth(context, null))
                .then(Commands.argument("hearth", StringArgumentType.word())
                        .executes(context -> hearth(context, StringArgumentType.getString(context, "hearth"))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> dungeon() {
        return Commands.argument("dungeon", StringArgumentType.word()).suggests((context, builder) -> {
            Dungeons dungeons = Dungeons.of(context.getSource().getServer().overworld());
            return SharedSuggestionProvider.suggest(Stream.concat(dungeons.all().stream().map(DungeonInstance::id),
                    Arrays.stream(WardenKind.values()).map(WardenKind::getSerializedName)).distinct(), builder);
        });
    }

    private static DungeonInstance dungeon(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String id = StringArgumentType.getString(context, "dungeon");
        DungeonInstance dungeon = Dungeons.of(context.getSource().getServer().overworld()).find(id);
        if (dungeon == null) {
            throw UNKNOWN.create(id);
        }
        return dungeon;
    }

    private static int stateHere(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        Dungeons dungeons = Dungeons.of(source.getServer().overworld());
        DungeonInstance nearest = null;
        double best = Double.MAX_VALUE;
        for (DungeonInstance dungeon : dungeons.all()) {
            double distance = source.getPosition().distanceToSqr(dungeon.bounds().getCenter().getCenter());
            if (distance < best) {
                best = distance;
                nearest = dungeon;
            }
        }
        if (nearest == null) {
            source.sendFailure(Component.translatable(TEXT + "none"));
            return 0;
        }
        return state(context, nearest);
    }

    private static int state(CommandContext<CommandSourceStack> context, DungeonInstance dungeon) {
        DungeonInspector.describe(dungeon).forEach(line -> context.getSource().sendSuccess(() -> line, false));
        return 1;
    }

    private static int flag(CommandContext<CommandSourceStack> context, boolean on, boolean permanent)
            throws CommandSyntaxException {
        DungeonInstance dungeon = dungeon(context);
        String flag = StringArgumentType.getString(context, "flag");
        dungeon.setFlag(flag, on, permanent);
        String key = !on ? "flag_off" : permanent ? "flag_on_permanent" : "flag_on";
        context.getSource().sendSuccess(() -> Component.translatable(TEXT + key, dungeon.id(), flag), true);
        return 1;
    }

    private static int resetAll(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        DungeonInstance dungeon = dungeon(context);
        dungeon.resetAll();
        context.getSource().sendSuccess(() -> Component.translatable(TEXT + "reset_all", dungeon.id()), true);
        return 1;
    }

    private static int resetSection(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        DungeonInstance dungeon = dungeon(context);
        String section = StringArgumentType.getString(context, "section");
        if (dungeon.plan().sections().stream().noneMatch(spec -> spec.id().equals(section))) {
            context.getSource().sendFailure(Component.translatable(TEXT + "no_section", dungeon.id(), section));
            return 0;
        }
        dungeon.resetSection(section);
        context.getSource().sendSuccess(() -> Component.translatable(TEXT + "reset", dungeon.id(), section), true);
        return 1;
    }

    private static int hearth(CommandContext<CommandSourceStack> context, String hearthId) throws CommandSyntaxException {
        DungeonInstance dungeon = dungeon(context);
        ServerPlayer player = context.getSource().getPlayerOrException();
        HearthSpec hearth = hearthId == null ? dungeon.plan().hearths().stream().findFirst().orElse(null)
                : dungeon.hearth(hearthId);
        if (hearth == null) {
            context.getSource().sendFailure(Component.translatable(TEXT + "no_hearth", dungeon.id(),
                    hearthId == null ? "-" : hearthId));
            return 0;
        }
        Vec3 at = Vec3.atBottomCenterOf(dungeon.site().world(hearth.respawn()));
        player.teleportTo(dungeon.level(), at.x, at.y, at.z, hearth.yaw() + dungeon.site().facing().toYRot(), 0.0F);
        Hearths.light(dungeon, player, hearth, true);
        context.getSource().sendSuccess(() -> Component.translatable(TEXT + "hearth", dungeon.id(), hearth.id()), true);
        return 1;
    }
}
