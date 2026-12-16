package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;

/**
 * {@code /ca dungeon ...}: one sub-command builder per stream, so each adds its own without touching the others. Texts
 * are {@code commands.corruptedadventure.dungeon.*}.
 */
public final class DungeonCommand {
    private DungeonCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("dungeon");
        DungeonBuildCommand.attach(root);
        DungeonMapCommand.attach(root);
        DungeonScanCommand.attach(root);
        DungeonStairsCommand.attach(root);
        DungeonStateCommand.attach(root);
        DungeonAnimCommand.attach(root);
        DungeonEncounterCommand.attach(root);
        // dungeons (D6): test regions and values for the client's fog.
        DungeonFxCommand.attach(root);
        return root;
    }
}
