package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.dungeon.encounter.Roster;
import nl.timtoys.corruptedadventure.dungeon.encounter.Rosters;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonMob;

/**
 * {@code /ca dungeon spawn <roster> [pos]} (D7): one mob of a roster, with its goals, outside every encounter (no wave,
 * no reset takes it; its mark names the dungeon {@code dev}). For looking at the placeholders and their attacks. A test
 * tool: plain texts.
 */
final class DungeonEncounterCommand {
    private DungeonEncounterCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("spawn").then(Commands.argument("roster", StringArgumentType.word())
                .suggests((context, builder) -> SharedSuggestionProvider.suggest(Rosters.ids(), builder))
                .executes(context -> spawn(context, context.getSource().getPosition()))
                .then(Commands.argument("pos", Vec3Argument.vec3())
                        .executes(context -> spawn(context, Vec3Argument.getVec3(context, "pos"))))));
    }

    private static int spawn(CommandContext<CommandSourceStack> context, Vec3 at) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        String id = StringArgumentType.getString(context, "roster");
        Roster roster = Rosters.of(id).orElse(null);
        if (roster == null) {
            source.sendFailure(Component.literal("No roster " + id + "; known: " + String.join(", ", Rosters.ids())));
            return 0;
        }
        ServerLevel level = source.getLevel();
        float yaw = source.getEntity() == null ? 0.0F : source.getEntity().getYRot() + 180.0F;
        Mob mob = roster.create(level, at, yaw, 0, 1);
        if (mob == null) {
            source.sendFailure(Component.literal("Roster " + id + " made no mob"));
            return 0;
        }
        DungeonMob.mark(mob, new DungeonMob.Mark("dev", "dev", id));
        level.addFreshEntity(mob);
        source.sendSuccess(() -> Component.literal("Spawned " + id + " at " + mob.blockPosition().toShortString()), true);
        return 1;
    }
}
