package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.storage.LevelResource;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.gen.BlockSite;
import nl.timtoys.corruptedadventure.dungeon.gen.StairAudit;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * {@code /ca dungeon stairs <kind>}: the stair audit on the dungeon as it stands in this world, read from its blocks
 * ({@link BlockSite}): every step still there, with head room under the temple's masonry and the land, and a way on and
 * off without a jump. Loads (and generates) the chunks its steps lie in. Writes every finding to
 * {@code ca_dungeon_stairs_<kind>.txt} in the world folder, for {@code tools/test/stair-scan.sh}. A test tool: plain
 * texts.
 */
final class DungeonStairsCommand {
    /** Findings shown in the answer; the file has them all. */
    private static final int SHOWN = 8;

    private DungeonStairsCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("stairs").then(Commands.argument("kind", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(
                        Arrays.stream(WardenKind.values()).map(WardenKind::getSerializedName), builder))
                .executes(DungeonStairsCommand::stairs)));
    }

    private static int stairs(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String name = StringArgumentType.getString(context, "kind");
        WardenKind kind = Arrays.stream(WardenKind.values()).filter(k -> k.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> failure("Unknown dungeon kind " + name));
        ServerLevel overworld = source.getServer().overworld();
        DungeonPlan plan = DungeonPlans.plan(kind, overworld).orElseThrow(() -> failure("No dungeon plan for " + name));
        int steps = StairAudit.treads(plan).size();
        List<StairAudit.Finding> findings = StairAudit.audit(plan, new BlockSite(overworld, plan.site()));
        List<String> lines = new ArrayList<>();
        BlockPos origin = plan.site().origin();
        lines.add("# " + name + " dungeon, seed " + overworld.getSeed() + ", origin " + origin.toShortString() + ", facing "
                + plan.site().facing() + ": " + steps + " treads, " + findings.size() + " findings");
        for (StairAudit.Finding finding : findings) {
            lines.add(finding + " (world " + plan.site().world(finding.local()).toShortString() + ")");
        }
        Path file = source.getServer().getWorldPath(LevelResource.ROOT).resolve("ca_dungeon_stairs_" + name + ".txt");
        try {
            Files.write(file, lines);
        } catch (IOException e) {
            throw failure("Could not write " + file + ": " + e.getMessage());
        }
        CorruptedAdventure.LOGGER.info("Dungeon stair audit written: {} ({} findings)", file.toAbsolutePath(), findings.size());
        StringBuilder text = new StringBuilder("Dungeon " + name + ": " + steps + " treads, " + findings.size()
                + " findings -> " + file.getFileName());
        for (int i = 1; i < lines.size() && i <= SHOWN; i++) {
            text.append('\n').append(lines.get(i));
        }
        source.sendSuccess(() -> Component.literal(text.toString()), false);
        return findings.size();
    }

    private static CommandSyntaxException failure(String text) {
        return new SimpleCommandExceptionType(Component.literal(text)).create();
    }
}
