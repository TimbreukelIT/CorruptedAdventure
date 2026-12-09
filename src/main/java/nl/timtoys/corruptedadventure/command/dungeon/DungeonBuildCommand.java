package nl.timtoys.corruptedadventure.command.dungeon;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.logging.LogUtils;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonBuilder;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.Embedder;
import nl.timtoys.corruptedadventure.dungeon.plan.PlanChecks;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.sample.SampleBlueprint;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.SpotContext;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.WardenSites;

import org.slf4j.Logger;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

/**
 * {@code /ca dungeon build <warden|sample> [here]} (the whole dungeon at once: at the temple, or with {@code here} at a
 * temple standing where you stand, its front facing you; {@code sample} is the engine's sample at the Veil temple),
 * {@code /ca dungeon tp <warden> <node>} and {@code /ca dungeon sweep <warden> <n>} (plan the dungeon for the world's
 * seed and the next n - 1: time, fallbacks, broken rules, the lowest and highest temple origin y; one log line per
 * seed with its temple origin). Development only; plain texts.
 */
final class DungeonBuildCommand {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String SAMPLE = "sample";
    private static final DynamicCommandExceptionType UNKNOWN =
            new DynamicCommandExceptionType(name -> Component.literal("Unknown dungeon: " + name));
    private static final DynamicCommandExceptionType NONE =
            new DynamicCommandExceptionType(name -> Component.literal("No dungeon for " + name
                    + " in this world (no blueprint; set [dungeons] devSample for the sample)"));

    private DungeonBuildCommand() {
    }

    static void attach(LiteralArgumentBuilder<CommandSourceStack> root) {
        root.then(Commands.literal("build").then(target(true)
                .executes(context -> build(context, false))
                .then(Commands.literal("here").executes(context -> build(context, true)))));
        root.then(Commands.literal("tp").then(target(false)
                .then(Commands.argument("node", StringArgumentType.word()).executes(DungeonBuildCommand::teleport))));
        root.then(Commands.literal("sweep").then(target(false)
                .then(Commands.argument("seeds", IntegerArgumentType.integer(1, 64)).executes(DungeonBuildCommand::sweep))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, String> target(boolean sample) {
        return Commands.argument("dungeon", StringArgumentType.word()).suggests((context, builder) ->
                SharedSuggestionProvider.suggest(Stream.concat(Arrays.stream(WardenKind.values())
                        .map(WardenKind::getSerializedName), sample ? Stream.of(SAMPLE) : Stream.empty()), builder));
    }

    /** The kind named, or null for the sample. */
    private static WardenKind kind(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String name = StringArgumentType.getString(context, "dungeon");
        if (name.equals(SAMPLE)) {
            return null;
        }
        return Arrays.stream(WardenKind.values()).filter(kind -> kind.getSerializedName().equals(name)).findFirst()
                .orElseThrow(() -> UNKNOWN.create(name));
    }

    private static int build(CommandContext<CommandSourceStack> context, boolean here) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerLevel level = source.getLevel();
        WardenKind named = kind(context);
        WardenKind kind = named == null ? WardenKind.VEIL : named;
        DungeonBlueprint blueprint = named == null ? SampleBlueprint.INSTANCE
                : DungeonPlans.blueprint(kind).orElseThrow(() -> NONE.create(kind.getSerializedName()));
        long start = System.nanoTime();
        DungeonPlan plan;
        if (here) {
            ServerPlayer player = source.getPlayerOrException();
            WardenSite site = new WardenSite(player.blockPosition(), player.getDirection().getOpposite());
            plan = blueprint.embed(new DungeonSite(kind, site, kind.temple().ports()), new LevelProbe(level, site),
                    level.getSeed());
        } else if (named == null) {
            ServerLevel overworld = source.getServer().overworld();
            level = overworld;
            long seed = overworld.getSeed();
            plan = DungeonPlans.embed(kind, blueprint, seed, new HeightContext(WardenSites.spot(kind, seed),
                    overworld.getChunkSource().getGenerator(), overworld.getChunkSource().randomState(), overworld));
        } else {
            level = source.getServer().overworld();
            plan = DungeonPlans.plan(kind, level).orElseThrow(() -> NONE.create(kind.getSerializedName()));
        }
        long planned = System.nanoTime();
        TempleCanvas canvas = new TempleCanvas(level, plan.site(), plan.bounds(), plan.site().world(plan.bounds()),
                level.getChunkSource().getGenerator(), level.getChunkSource().randomState());
        DungeonBuilder.build(plan, canvas, blueprint.style());
        long built = System.nanoTime();
        BlockPos entry = plan.site().world(plan.marks().getOrDefault("entry", plan.site().local(plan.site().origin())));
        List<String> problems = PlanChecks.problems(blueprint.graph(), plan);
        DungeonPlan done = plan;
        source.sendSuccess(() -> Component.literal(String.format("Built the %s dungeon (%d elements): planned in %d ms, "
                        + "built in %d ms; entry at %d %d %d; %s", named == null ? SAMPLE : kind.getSerializedName(),
                done.elements().size(), (planned - start) / 1_000_000, (built - planned) / 1_000_000, entry.getX(),
                entry.getY(), entry.getZ(), problems.isEmpty() ? "no broken rules" : "broken rules: " + problems)), true);
        return 1;
    }

    private static int teleport(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        WardenKind kind = kind(context);
        if (kind == null) {
            throw UNKNOWN.create(SAMPLE);
        }
        ServerLevel overworld = source.getServer().overworld();
        DungeonPlan plan = DungeonPlans.plan(kind, overworld).orElseThrow(() -> NONE.create(kind.getSerializedName()));
        String node = StringArgumentType.getString(context, "node");
        BlockPos mark = plan.marks().get(node.contains(".") ? node : "node." + node);
        if (mark == null) {
            source.sendFailure(Component.literal("No node " + node + "; marks: " + plan.marks().keySet()));
            return 0;
        }
        BlockPos at = plan.site().world(mark);
        source.getPlayerOrException().teleportTo(overworld, at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                source.getPlayerOrException().getYRot(), 0.0F);
        return 1;
    }

    private static int sweep(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        WardenKind kind = kind(context);
        if (kind == null) {
            throw UNKNOWN.create(SAMPLE);
        }
        DungeonBlueprint blueprint = DungeonPlans.blueprint(kind).orElseThrow(() -> NONE.create(kind.getSerializedName()));
        ServerLevel overworld = source.getServer().overworld();
        if (!(overworld.getChunkSource().getGenerator() instanceof NoiseBasedChunkGenerator generator)) {
            throw NONE.create(kind.getSerializedName());
        }
        int seeds = IntegerArgumentType.getInteger(context, "seeds");
        long fallbacks = Embedder.fallbacks();
        long slowest = 0;
        long total = 0;
        int broken = 0;
        long lowSeed = 0;
        long highSeed = 0;
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int i = 0; i < seeds; i++) {
            long seed = overworld.getSeed() + i;
            SiteSpot spot = kind.temple().locate(new SpotContext(kind, seed, RingLayout.current()));
            RandomState random = RandomState.create(generator.generatorSettings().value(),
                    overworld.registryAccess().lookupOrThrow(Registries.NOISE), seed);
            long start = System.nanoTime();
            DungeonPlan plan = DungeonPlans.embedIsolated(kind, blueprint, seed,
                    new HeightContext(spot, generator, random, overworld));
            long took = System.nanoTime() - start;
            total += took;
            slowest = Math.max(slowest, took);
            List<String> problems = PlanChecks.problems(blueprint.graph(), plan);
            if (!problems.isEmpty()) {
                broken++;
            }
            BlockPos origin = plan.site().origin();
            if (origin.getY() < low) {
                low = origin.getY();
                lowSeed = seed;
            }
            if (origin.getY() > high) {
                high = origin.getY();
                highSeed = seed;
            }
            LOGGER.info("{} dungeon sweep, seed {}: temple origin {} {} {}, {} ms, {} broken rules", kind.getSerializedName(),
                    seed, origin.getX(), origin.getY(), origin.getZ(), took / 1_000_000, problems.size());
        }
        long fellBack = Embedder.fallbacks() - fallbacks;
        long average = total / seeds / 1_000_000;
        long max = slowest / 1_000_000;
        int brokenPlans = broken;
        String heights = String.format("temple origin y %d (seed %d) to %d (seed %d)", low, lowSeed, high, highSeed);
        source.sendSuccess(() -> Component.literal(String.format("%s dungeon over %d seeds: %d fallbacks, %d with broken "
                + "rules, plan %d ms on average, %d ms at most; %s (every seed in the log)", kind.getSerializedName(),
                seeds, fellBack, brokenPlans, average, max, heights)), true);
        return seeds;
    }

    /** The terrain as the world has it now (for {@code here}): the heightmaps of the level. */
    private record LevelProbe(ServerLevel level, WardenSite site) implements TerrainProbe {
        @Override
        public int surface(int x, int z) {
            BlockPos world = site.world(x, 0, z);
            return level.getHeight(Heightmap.Types.WORLD_SURFACE, world.getX(), world.getZ()) - site.origin().getY();
        }

        @Override
        public int floor(int x, int z) {
            BlockPos world = site.world(x, 0, z);
            return level.getHeight(Heightmap.Types.OCEAN_FLOOR, world.getX(), world.getZ()) - site.origin().getY();
        }
    }
}
