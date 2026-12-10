package nl.timtoys.corruptedadventure.command.dungeon;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.worldgen.dungeon.DungeonExport;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

/**
 * Sub-commands of {@code /ca dungeon} for the underground guard and scan (D3): {@code export <kind>} writes the dungeon's
 * underground as {@code ca_dungeon_<kind>.json} in the world folder ({@link DungeonExport}), for
 * {@code tools/test/dungeon-scan.sh}. A test tool: plain texts.
 */
final class DungeonScanCommand {
    private DungeonScanCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("export").then(Commands.argument("kind", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(WardenKind.values()).map(WardenKind::getSerializedName), builder))
                .executes(DungeonScanCommand::export)));
    }

    private static int export(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "kind");
        WardenKind kind = Arrays.stream(WardenKind.values()).filter(k -> k.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> failure("Unknown dungeon kind " + name));
        ServerLevel overworld = source.getServer().overworld();
        DungeonPlan plan = DungeonPlans.plan(kind, overworld).orElseThrow(() -> failure("No dungeon plan for " + name));
        JsonObject json = DungeonExport.json(plan, kind.temple().ports());
        Path file = source.getServer().getWorldPath(LevelResource.ROOT).resolve("ca_dungeon_" + name + ".json");
        try {
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json));
        } catch (IOException e) {
            throw failure("Could not write " + file + ": " + e.getMessage());
        }
        CorruptedAdventure.LOGGER.info("Dungeon export written: {}", file.toAbsolutePath());
        int elements = plan.elements().size();
        source.sendSuccess(() -> Component.literal("Dungeon " + name + ": " + elements + " elements -> " + file.getFileName()),
                false);
        return elements;
    }

    private static CommandSyntaxException failure(String text) {
        return new SimpleCommandExceptionType(Component.literal(text)).create();
    }
}
