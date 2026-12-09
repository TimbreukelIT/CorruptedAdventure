package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;

/** Sub-commands of {@code /ca dungeon}: build, tp and sweep: the engine core (D1). Empty until that stream adds them. */
final class DungeonBuildCommand {
    private DungeonBuildCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
    }
}
