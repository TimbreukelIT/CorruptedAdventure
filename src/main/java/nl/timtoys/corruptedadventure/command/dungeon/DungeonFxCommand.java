package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.network.DungeonRegionsPayload;
import nl.timtoys.corruptedadventure.network.DungeonStatePayload;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Development only (D6): test regions and state values for the client's dungeon fog, sent straight to the player who
 * runs it, without a dungeon. {@code /ca dungeon fx region <kind> <id> <profile> <density> <from> <to>} adds or replaces
 * a region of that kind's table and sends the whole table; {@code fx value <kind> <key> <value>} sends one value (the
 * lamps: {@code fog.<id>}); {@code fx clear <kind>} sends an empty table. The table lives only in this server's memory.
 * A real dungeon of the same kind nearby overwrites it when the player comes into its range, so test with a kind whose
 * dungeon is far away. Through RCON: {@code execute as <player> at @s run ca dungeon fx ...}.
 */
final class DungeonFxCommand {
    private static final DynamicCommandExceptionType UNKNOWN = new DynamicCommandExceptionType(
            name -> Component.literal("Unknown warden kind: " + name));
    private static final Map<UUID, Map<WardenKind, Map<String, DungeonRegionsPayload.Region>>> TABLES =
            new ConcurrentHashMap<>();

    private DungeonFxCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("fx")
                .then(Commands.literal("region").then(kind().then(Commands.argument("id", StringArgumentType.word())
                        .then(Commands.argument("profile", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                                        new String[]{"veil_mist", "veil_low", "veil_seep", "veil_plume", "none"}, builder))
                                .then(Commands.argument("density", FloatArgumentType.floatArg(0.0F, 1.0F))
                                        .then(Commands.argument("from", BlockPosArgument.blockPos())
                                                .then(Commands.argument("to", BlockPosArgument.blockPos())
                                                        .executes(DungeonFxCommand::region))))))))
                .then(Commands.literal("value").then(kind().then(Commands.argument("key", StringArgumentType.string())
                        .then(Commands.argument("value", FloatArgumentType.floatArg())
                                .executes(DungeonFxCommand::value)))))
                .then(Commands.literal("clear").then(kind().executes(DungeonFxCommand::clear))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> kind() {
        return Commands.argument("kind", StringArgumentType.word()).suggests((context, builder) ->
                SharedSuggestionProvider.suggest(Arrays.stream(WardenKind.values()).map(WardenKind::getSerializedName),
                        builder));
    }

    private static WardenKind kind(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "kind");
        return Arrays.stream(WardenKind.values()).filter(kind -> kind.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> UNKNOWN.create(name));
    }

    private static int region(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        WardenKind kind = kind(context);
        String id = StringArgumentType.getString(context, "id");
        BoundingBox box = BoundingBox.fromCorners(BlockPosArgument.getBlockPos(context, "from"),
                BlockPosArgument.getBlockPos(context, "to"));
        DungeonRegionsPayload.Region region = new DungeonRegionsPayload.Region(id, box,
                StringArgumentType.getString(context, "profile"), FloatArgumentType.getFloat(context, "density"),
                Optional.empty());
        Map<String, DungeonRegionsPayload.Region> table = TABLES
                .computeIfAbsent(player.getUUID(), uuid -> new EnumMap<>(WardenKind.class))
                .computeIfAbsent(kind, k -> new LinkedHashMap<>());
        table.put(id, region);
        PacketDistributor.sendToPlayer(player, new DungeonRegionsPayload(kind, new ArrayList<>(table.values())));
        context.getSource().sendSuccess(() -> Component.literal(String.format("Test region %s (%s, density %.2f) %s; "
                + "%d in the %s table", id, region.fog(), region.density(), box, table.size(),
                kind.getSerializedName())), false);
        return table.size();
    }

    private static int value(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        WardenKind kind = kind(context);
        String key = StringArgumentType.getString(context, "key");
        float value = FloatArgumentType.getFloat(context, "value");
        PacketDistributor.sendToPlayer(player, new DungeonStatePayload(kind, Map.of(key, value)));
        context.getSource().sendSuccess(() -> Component.literal("Test value " + key + " = " + value), false);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        WardenKind kind = kind(context);
        Map<WardenKind, Map<String, DungeonRegionsPayload.Region>> tables = TABLES.get(player.getUUID());
        if (tables != null) {
            tables.remove(kind);
        }
        PacketDistributor.sendToPlayer(player, new DungeonRegionsPayload(kind, List.of()));
        context.getSource().sendSuccess(() -> Component.literal("Cleared the test regions of "
                + kind.getSerializedName()), false);
        return 1;
    }
}
