package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.dev.DevPlans;
import nl.timtoys.corruptedadventure.dungeon.dev.PlanMap;

import javax.annotation.Nullable;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

/**
 * {@code /ca dungeon map <kind|sample> [y]}: the plan maps of a dungeon of this world (D2, dev): a PNG and a text per
 * floor and the mission graph, in {@code dungeon-maps/} of the server's directory ({@code run/} in dev). {@code y}
 * draws only the floor with that walking surface, LOCAL to the temple site like everything in a plan (the floors the
 * command lists), not a world y.
 */
final class DungeonMapCommand {
    static final String DIRECTORY = "dungeon-maps";

    private DungeonMapCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("map").then(Commands.argument("target", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(DevPlans.names(), builder))
                .executes(context -> map(context.getSource(), StringArgumentType.getString(context, "target"), null))
                .then(Commands.argument("y", IntegerArgumentType.integer())
                        .executes(context -> map(context.getSource(), StringArgumentType.getString(context, "target"),
                                IntegerArgumentType.getInteger(context, "y"))))));
    }

    private static int map(CommandSourceStack source, String target, @Nullable Integer floorY) throws CommandSyntaxException {
        DevPlans.Target dungeon;
        try {
            dungeon = DevPlans.resolve(target, source.getServer().overworld());
        } catch (IllegalArgumentException e) {
            throw new SimpleCommandExceptionType(Component.literal(e.getMessage())).create();
        }
        Path dir = source.getServer().getServerDirectory().resolve(DIRECTORY).toAbsolutePath().normalize();
        long start = System.nanoTime();
        List<Path> written;
        try {
            written = floorY == null ? PlanMap.writeAll(dungeon.plan(), dungeon.graph(), dungeon.name(), dir)
                    : PlanMap.writeFloor(dungeon.plan(), dungeon.name(), floorY, dir);
        } catch (IOException e) {
            CorruptedAdventure.LOGGER.warn("Dungeon map of {} failed", target, e);
            throw new SimpleCommandExceptionType(Component.literal("Writing the map failed: " + e.getMessage())).create();
        }
        long millis = (System.nanoTime() - start) / 1_000_000L;
        StringBuilder text = new StringBuilder("Dungeon map " + dungeon.name() + ": " + written.size() + " files in " + dir
                + " (" + millis + " ms), local floors " + PlanMap.floors(dungeon.plan()) + ", in the world at y "
                + PlanMap.worldFloors(dungeon.plan()));
        written.forEach(file -> text.append("\n").append(file.getFileName()));
        source.sendSuccess(() -> Component.literal(text.toString()), false);
        return written.size();
    }
}
