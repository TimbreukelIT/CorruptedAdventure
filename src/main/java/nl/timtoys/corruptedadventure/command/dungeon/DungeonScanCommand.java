package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;

/** Sub-commands of {@code /ca dungeon}: export: the underground guard and scan (D3). Empty until that stream adds them. */
final class DungeonScanCommand {
    private DungeonScanCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
    }
}
