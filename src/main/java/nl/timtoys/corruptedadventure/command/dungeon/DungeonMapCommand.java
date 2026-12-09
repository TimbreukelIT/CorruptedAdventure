package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;

/** Sub-commands of {@code /ca dungeon}: map: the view loop (D2). Empty until that stream adds them. */
final class DungeonMapCommand {
    private DungeonMapCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
    }
}
