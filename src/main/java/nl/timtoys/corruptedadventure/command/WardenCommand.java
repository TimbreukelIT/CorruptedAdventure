package nl.timtoys.corruptedadventure.command;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.SealProgress;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornAttack;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornWarden;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunAttack;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWarden;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.entity.warden.veil.VeilAttack;
import nl.timtoys.corruptedadventure.ring.RingWorld;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundAttack;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWarden;

import java.util.Arrays;
import java.util.Locale;
import java.util.stream.Stream;

/**
 * {@code /ca warden ...} for tests: {@code locate}, {@code tp <warden>}, {@code wake <warden>}, {@code reset <warden>},
 * {@code strike <warden> <attack>} (one attack of the awake warden at you, for the motion checks with {@code /tick step};
 * the Sun Warden's, the Veil Warden's, the Ashsworn's and the Unbound Warden's),
 * {@code seal <players> <warden> <broken>}, {@code build <warden>} (places the temple where you stand, its front facing
 * you, and moves the arena there) and {@code forget <warden>} (back to the natural site). Works on the arenas of the
 * dimension of the source. Texts are {@code commands.corruptedadventure.warden.*}.
 */
final class WardenCommand {
    private static final String KEY = "commands.corruptedadventure.warden.";
    private static final DynamicCommandExceptionType NO_ARENA =
            new DynamicCommandExceptionType(name -> Component.translatable(KEY + "no_arena", name));
    private static final DynamicCommandExceptionType UNKNOWN =
            new DynamicCommandExceptionType(name -> Component.translatable(KEY + "unknown", name));

    private WardenCommand() {
    }

    static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("warden")
                .then(Commands.literal("locate").executes(context -> locate(context.getSource())))
                .then(Commands.literal("tp").then(warden().executes(WardenCommand::teleport)))
                .then(Commands.literal("wake").then(warden().executes(WardenCommand::wake)))
                .then(Commands.literal("reset").then(warden().executes(WardenCommand::reset)))
                .then(Commands.literal("strike").then(warden().then(Commands.argument("attack", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(attackNames(context), builder))
                        .executes(WardenCommand::strike))))
                .then(Commands.literal("build").then(warden().executes(WardenCommand::buildTemple)))
                .then(Commands.literal("forget").then(warden().executes(WardenCommand::forget)))
                .then(Commands.literal("seal")
                        .then(Commands.argument("players", EntityArgument.players())
                                .then(warden().then(Commands.argument("broken", BoolArgumentType.bool())
                                        .executes(WardenCommand::seal)))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> warden() {
        return Commands.argument("warden", StringArgumentType.word()).suggests((context, builder) ->
                SharedSuggestionProvider.suggest(Arrays.stream(WardenKind.values()).map(WardenKind::getSerializedName), builder));
    }

    private static WardenKind kind(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "warden");
        return Arrays.stream(WardenKind.values()).filter(kind -> kind.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> UNKNOWN.create(name));
    }

    private static WardenArena arena(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenKind kind = kind(context);
        WardenArena arena = WardenArenas.of(context.getSource().getLevel()).get(kind);
        if (arena == null) {
            throw NO_ARENA.create(kind.title());
        }
        return arena;
    }

    private static int locate(CommandSourceStack source) {
        WardenArenas arenas = WardenArenas.of(source.getLevel());
        for (WardenKind kind : WardenKind.values()) {
            WardenArena arena = arenas.get(kind);
            if (arena == null) {
                source.sendSuccess(() -> Component.translatable(KEY + "no_arena", kind.title()), false);
            } else {
                BlockPos at = arena.site().origin();
                source.sendSuccess(() -> Component.translatable(KEY + "locate", kind.title(), kind.seal(), at.getX(),
                        at.getY(), at.getZ(), arena.status().name(), Integer.bitCount(arena.filledPedestals())), false);
            }
        }
        return arenas.all().size();
    }

    private static int teleport(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenArena arena = arena(context);
        ServerPlayer player = context.getSource().getPlayerOrException();
        Vec3 exit = arena.exit();
        player.teleportTo(context.getSource().getLevel(), exit.x, exit.y, exit.z,
                arena.site().facing().getOpposite().toYRot(), 0.0F);
        return 1;
    }

    private static int wake(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenArena arena = arena(context);
        ServerLevel level = context.getSource().getLevel();
        // The temple's chunk must be there for the snapshot and the statue.
        level.getChunkAt(arena.site().origin());
        boolean woke = arena.wake(level, true);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (woke ? "woke" : "not_asleep"),
                arena.kind().title()), true);
        return woke ? 1 : 0;
    }

    /** The attacks {@code strike} knows for the warden typed so far, lower case. */
    private static Stream<String> attackNames(CommandContext<CommandSourceStack> context) {
        String warden = StringArgumentType.getString(context, "warden");
        Stream<? extends Enum<?>> attacks = Stream.empty();
        if (warden.equals(WardenKind.SUN.getSerializedName())) {
            attacks = Arrays.stream(SunAttack.values());
        }
        // The Veil Warden (motion M1).
        if (warden.equals(WardenKind.VEIL.getSerializedName())) {
            attacks = Arrays.stream(VeilAttack.values());
        }
        if (warden.equals(WardenKind.ASH.getSerializedName())) {
            attacks = Arrays.stream(AshswornAttack.values());
        }
        if (warden.equals(WardenKind.UNBOUND.getSerializedName())) {
            attacks = Arrays.stream(UnboundAttack.values());
        }
        return attacks.map(attack -> attack.name().toLowerCase(Locale.ROOT));
    }

    /** Starts one attack of the awake warden at the player who runs it; nothing when it is asleep, stunned or busy. */
    private static int strike(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenArena arena = arena(context);
        ServerPlayer player = context.getSource().getPlayerOrException();
        String name = StringArgumentType.getString(context, "attack");
        if (arena.warden(context.getSource().getLevel()) instanceof UnboundWarden unbound) {
            return strikeUnbound(context, arena, unbound, player, name);
        }
        SealWarden warden = arena.warden(context.getSource().getLevel());
        SunAttack attack = Arrays.stream(SunAttack.values()).filter(each -> each.name().equalsIgnoreCase(name))
                .findFirst().orElse(null);
        boolean struck = attack != null && warden instanceof SunWarden sun
                && sun.mayStrike() && sun.strike(attack, player)
                || strikeVeil(warden, name, player)
                || strikeAshsworn(warden, name, player);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (struck ? "struck" : "cannot_strike"),
                arena.kind().title(), name), true);
        return struck ? 1 : 0;
    }

    /** M1: the Veil Warden's attacks ({@code sweep}, {@code thrust}, {@code strike}, {@code slam}, ...). */
    private static boolean strikeVeil(SealWarden warden, String name, ServerPlayer player) {
        VeilAttack attack = Arrays.stream(VeilAttack.values()).filter(each -> each.name().equalsIgnoreCase(name))
                .findFirst().orElse(null);
        return attack != null && warden instanceof TheVeilWarden veil && veil.mayStrike() && veil.strike(attack, player);
    }

    /** The Unbound Warden's attack by name ({@code sweep}, {@code chain}, {@code mantle}, {@code plate}, {@code slam}), in his phase's stance. */
    private static int strikeUnbound(CommandContext<CommandSourceStack> context, WardenArena arena, UnboundWarden unbound,
                                     ServerPlayer player, String name) {
        UnboundAttack attack = Arrays.stream(UnboundAttack.values()).filter(each -> each.name().equalsIgnoreCase(name))
                .findFirst().orElse(null);
        boolean struck = attack != null && unbound.mayStrike() && unbound.strike(attack, player);
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (struck ? "struck" : "cannot_strike"),
                arena.kind().title(), name), true);
        return struck ? 1 : 0;
    }

    /** M3: the Ashsworn's attacks ({@code sweep}, {@code slam}, {@code grab}, {@code grab_string}, ...). */
    private static boolean strikeAshsworn(SealWarden warden, String name, ServerPlayer player) {
        AshswornAttack attack = Arrays.stream(AshswornAttack.values()).filter(each -> each.name().equalsIgnoreCase(name))
                .findFirst().orElse(null);
        return attack != null && warden instanceof AshswornWarden ash && ash.mayStrike() && ash.strike(attack, player);
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenArena arena = arena(context);
        arena.reset(context.getSource().getLevel());
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "reset", arena.kind().title()), true);
        return 1;
    }

    private static int buildTemple(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenKind kind = kind(context);
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        ServerPlayer player = source.getPlayerOrException();
        TempleLayout layout = kind.temple().layout();
        // The front faces the player, whose feet are the arena floor.
        WardenSite site = new WardenSite(player.blockPosition(), player.getDirection().getOpposite());
        WardenArenas arenas = WardenArenas.of(level);
        arenas.remove(level, kind.getSerializedName());
        BoundingBox bounds = site.world(layout.bounds());
        kind.temple().build(new TempleCanvas(level, site, layout, bounds, level.getChunkSource().getGenerator(),
                level.getChunkSource().randomState()));
        arenas.add(level, kind.getSerializedName(), kind, site);
        source.sendSuccess(() -> Component.translatable(KEY + "built", kind.title()), true);
        return 1;
    }

    private static int forget(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenKind kind = kind(context);
        ServerLevel level = context.getSource().getLevel();
        WardenArenas arenas = WardenArenas.of(level);
        arenas.remove(level, kind.getSerializedName());
        if (level == level.getServer().overworld() && RingWorld.isActive(level.getServer())) {
            arenas.add(level, kind.getSerializedName(), kind, WardenSites.site(kind, level));
        }
        context.getSource().sendSuccess(() -> Component.translatable(KEY + "forgot", kind.title()), true);
        return 1;
    }

    private static int seal(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        WardenKind kind = kind(context);
        boolean broken = BoolArgumentType.getBool(context, "broken");
        var players = EntityArgument.getPlayers(context, "players");
        players.forEach(player -> SealProgress.set(player, kind, broken));
        context.getSource().sendSuccess(() -> Component.translatable(KEY + (broken ? "seal_broken" : "seal_whole"),
                kind.seal(), players.size()), true);
        return players.size();
    }
}
