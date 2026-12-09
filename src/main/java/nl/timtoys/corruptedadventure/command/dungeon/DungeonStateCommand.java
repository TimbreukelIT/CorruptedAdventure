package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;

/** Sub-commands of {@code /ca dungeon}: state, flag, reset and hearth: the runtime (D4). Empty until that stream adds them. */
final class DungeonStateCommand {
    private DungeonStateCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
    }
}
