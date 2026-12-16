package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.VeilDungeonConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.RegionSpec;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonContext;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystem;
import nl.timtoys.corruptedadventure.dungeon.runtime.LoadedChunks;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.CHAPTER;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_FLOOR;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_RADIUS;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_X;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_Z;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.LOWER;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.SIDE_DOOR_Z;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.TOWER_RADIUS;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.TOWER_STAIR;

/**
 * De Onderkerk's own behaviour, server-side, one per running dungeon:
 * <ul>
 * <li>the veil lamps: each one's state as the transient flag {@code lamp.<id>}; enough burning at once in a
 * {@code veil_lamp} mechanism's box sets its {@code args.sets} for good (two in the crypt open the chapter house);
 * per region the value {@code fog.<region>}: {@link #THINNING} times the share of its lamps that burn, by which the
 * client thins the mist (D6: density times one minus the value);</li>
 * <li>the Lanternbearer's fall: his light drifts from the chapter house to the middle pillar and burns there for good
 * (the crypt's lamps are the mechanism's work);</li>
 * <li>the breath of the mist font: with players in it, every {@code breathIntervalSeconds} a warning (the mist gathers in
 * the middle, a rumble, one stroke of the bell), then a white wave over the floor, {@code breathHeight} high: blindness
 * and slowness, no damage; on the platforms and the stair above it nothing happens;</li>
 * <li>the bell strikes once when the Veil Warden goes from its first phase into its second.</li>
 * </ul>
 */
public final class VeilDungeonSystem implements DungeonSystem {
    public static final String ID = "veil";
    public static final String LAMP = "lamp.";
    public static final String FOG = "fog.";
    static final String FONT_SECTION = "bron";
    static final int LANTERN_FLIGHT_TICKS = 60;
    private static final int REFRESH_TICKS = 20;
    private static final String MIDDLE = "lamp.middle";
    /** How far all of a region's lamps thin its mist: never quite away. */
    public static final float THINNING = 0.75F;

    private int clock;
    /** Ticks to the next breath; -1 while nobody is in the font. */
    private int breathIn = -1;
    private int lastPhase = -1;
    /** Ticks the Lanternbearer's light has been on its way; -1 while it is not. */
    private int flight = -1;
    /** It came home once: after a reset of the crypt it is put back without the flight. */
    private boolean lanternHome;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public void tick(DungeonContext c) {
        clock++;
        if (clock % REFRESH_TICKS == 1) {
            refresh(c);
        }
        bell(c);
        breath(c);
        lantern(c);
    }

    @Override
    public void onSignal(DungeonContext c, BlockPos pos, String signal, @Nullable ServerPlayer by) {
        if (VeilLampBlock.SIGNAL.equals(signal)) {
            refresh(c);
        }
    }

    @Override
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("lanternHome", lanternHome);
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        lanternHome = tag.getBoolean("lanternHome");
    }

    // ------------------------------------------------------------------ lamps

    /** The lamp flags, the flags the lamps set together and the fog values, from the lamps as they burn now. */
    void refresh(DungeonContext c) {
        DungeonPlan plan = c.plan();
        ServerLevel level = c.level();
        for (Map.Entry<String, BlockPos> mark : plan.marks().entrySet()) {
            if (!mark.getKey().startsWith(LAMP)) {
                continue;
            }
            BlockPos pos = plan.site().world(mark.getValue());
            if (LoadedChunks.has(level, pos)) {
                boolean lit = VeilLampBlock.isLit(level.getBlockState(pos));
                if (c.flag(mark.getKey()) != lit) {
                    c.setFlag(mark.getKey(), lit, false);
                }
            }
        }
        for (MechanismSpec spec : plan.mechanisms()) {
            String sets = spec.args().get("sets");
            if (spec.type().equals(VeilLampMechanism.TYPE) && sets != null && !c.flag(sets)
                    && lit(c, spec) >= Integer.parseInt(spec.args().getOrDefault("needed", "2"))) {
                c.setFlag(sets, true, true);
            }
        }
        for (RegionSpec region : plan.regions()) {
            int total = 0;
            int lit = 0;
            for (Map.Entry<String, BlockPos> mark : plan.marks().entrySet()) {
                if (mark.getKey().startsWith(LAMP) && region.box().isInside(mark.getValue())) {
                    total++;
                    lit += c.flag(mark.getKey()) ? 1 : 0;
                }
            }
            if (total > 0) {
                float share = THINNING * lit / total;
                if (c.value(FOG + region.id()) != share) {
                    c.setValue(FOG + region.id(), share);
                }
            }
        }
    }

    /** How many lamps in the mechanism's box burn. */
    private static int lit(DungeonContext c, MechanismSpec spec) {
        int lit = 0;
        for (Map.Entry<String, BlockPos> mark : c.plan().marks().entrySet()) {
            if (mark.getKey().startsWith(LAMP) && spec.box().isInside(mark.getValue()) && c.flag(mark.getKey())) {
                lit++;
            }
        }
        return lit;
    }

    // ------------------------------------------------------------------ the Lanternbearer's light

    private void lantern(DungeonContext c) {
        if (!c.flag(VeilDungeonBlueprint.MINIBOSS_DEAD)) {
            return;
        }
        DungeonPlan plan = c.plan();
        ServerLevel level = c.level();
        BlockPos home = plan.site().world(plan.marks().getOrDefault(MIDDLE, VeilDungeonLayout.MIDDLE_LAMP));
        if (!LoadedChunks.has(level, home) || isFixedLamp(level.getBlockState(home))) {
            flight = -1;
            return;
        }
        if (lanternHome) {
            place(level, home, false);
            return;
        }
        flight++;
        Vec3 at = plan.site().world(along(plan, flight / (double) LANTERN_FLIGHT_TICKS));
        if (flight % 2 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 3, 0.08, 0.08, 0.08, 0.005);
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 1, 0.1, 0.1, 0.1, 0.01);
        }
        if (flight == 0) {
            level.playSound(null, at.x, at.y, at.z, SoundEvents.SOUL_ESCAPE, SoundSource.BLOCKS, 2.0F, 0.6F);
        }
        if (flight >= LANTERN_FLIGHT_TICKS) {
            place(level, home, true);
            lanternHome = true;
            flight = -1;
            c.markDirty();
        }
    }

    private static boolean isFixedLamp(BlockState state) {
        return state.getBlock() instanceof VeilLampBlock && state.getValue(VeilLampBlock.PHASE) == VeilLampBlock.Phase.FIXED;
    }

    private static void place(ServerLevel level, BlockPos home, boolean loud) {
        level.setBlock(home, ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState()
                .setValue(VeilLampBlock.PHASE, VeilLampBlock.Phase.FIXED), Block.UPDATE_ALL);
        if (loud) {
            level.playSound(null, home, SoundEvents.SOUL_ESCAPE.value(), SoundSource.BLOCKS, 2.0F, 0.8F);
            level.playSound(null, home, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 0.7F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, home.getX() + 0.5, home.getY() + 0.5, home.getZ() + 0.5,
                    16, 0.25, 0.3, 0.25, 0.02);
        }
    }

    /**
     * The light's way from the chapter house through its door to the middle pillar, in plan coordinates as
     * {@link nl.timtoys.corruptedadventure.temple.WardenSite#world(Vec3)} takes them (a block's middle at its own x and z).
     */
    static Vec3 along(DungeonPlan plan, double t) {
        BlockPos start = plan.marks().getOrDefault("node.kapittel", new BlockPos(30, LOWER, -8));
        BlockPos home = plan.marks().getOrDefault(MIDDLE, VeilDungeonLayout.MIDDLE_LAMP);
        Vec3 a = new Vec3(start.getX(), start.getY() + 1.5, start.getZ());
        Vec3 door = new Vec3(CHAPTER.minX() - 3, LOWER + 1.5, SIDE_DOOR_Z);
        Vec3 b = new Vec3(home.getX(), home.getY() + 0.5, home.getZ());
        double first = a.distanceTo(door);
        double whole = first + door.distanceTo(b);
        double d = Math.max(0.0, Math.min(1.0, t)) * whole;
        return d <= first ? a.lerp(door, d / first) : door.lerp(b, (d - first) / (whole - first));
    }

    // ------------------------------------------------------------------ the breath of the font

    private void breath(DungeonContext c) {
        List<ServerPlayer> players = c.playersIn(FONT_SECTION);
        if (players.isEmpty()) {
            breathIn = -1;
            return;
        }
        VeilDungeonConfig config = ServerConfig.VEIL_DUNGEON;
        int interval = config.breathIntervalSeconds.get() * 20;
        int warning = Math.min(config.breathWarningSeconds.get() * 20, interval - 1);
        if (breathIn < 0) {
            breathIn = interval;
        }
        breathIn--;
        if (breathIn == warning) {
            warn(c);
        }
        if (breathIn < warning && breathIn > 0 && breathIn % 4 == 0) {
            gather(c);
        }
        if (breathIn <= 0) {
            wave(c, players, config);
            breathIn = interval;
        }
    }

    private static void warn(DungeonContext c) {
        Vec3 centre = c.plan().site().world(new Vec3(FONT_X, FONT_FLOOR + 1.0, FONT_Z));
        ServerLevel level = c.level();
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.DEEPSLATE_BREAK, SoundSource.HOSTILE, 2.0F, 0.5F);
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.HOSTILE, 0.6F,
                0.5F);
        VeilBell.strike(level, c.plan());
    }

    /** The mist drawn in from the wall towards the middle. */
    private static void gather(DungeonContext c) {
        ServerLevel level = c.level();
        DungeonPlan plan = c.plan();
        for (int i = 0; i < 16; i++) {
            double angle = i * Math.PI / 8.0;
            double r = FONT_RADIUS - 1.0;
            Vec3 from = plan.site().world(new Vec3(FONT_X + Math.cos(angle) * r, FONT_FLOOR + 1.3,
                    FONT_Z + Math.sin(angle) * r));
            Vec3 centre = plan.site().world(new Vec3(FONT_X, FONT_FLOOR + 1.3, FONT_Z));
            Vec3 in = centre.subtract(from).normalize();
            level.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, in.x, 0.0, in.z, 0.25);
        }
    }

    private static void wave(DungeonContext c, List<ServerPlayer> players, VeilDungeonConfig config) {
        ServerLevel level = c.level();
        DungeonPlan plan = c.plan();
        int height = config.breathHeight.get();
        for (int i = 0; i < 32; i++) {
            double angle = i * Math.PI / 16.0;
            for (int y = 0; y < height; y++) {
                Vec3 from = plan.site().world(new Vec3(FONT_X + Math.cos(angle), FONT_FLOOR + 1.3 + y,
                        FONT_Z + Math.sin(angle)));
                Vec3 out = plan.site().world(new Vec3(FONT_X + Math.cos(angle) * 2.0, FONT_FLOOR + 1.3 + y,
                        FONT_Z + Math.sin(angle) * 2.0)).subtract(from).normalize();
                level.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, out.x, 0.0, out.z, 0.6);
            }
        }
        Vec3 centre = plan.site().world(new Vec3(FONT_X, FONT_FLOOR + 1.0, FONT_Z));
        level.playSound(null, centre.x, centre.y, centre.z, SoundEvents.PHANTOM_SWOOP, SoundSource.HOSTILE, 2.0F, 0.5F);
        int blind = config.breathBlindnessSeconds.get() * 20;
        int slow = config.breathSlownessSeconds.get() * 20;
        for (ServerPlayer player : players) {
            if (player.isCreative() || player.isSpectator() || !caught(plan, player.position(), height)) {
                continue;
            }
            if (blind > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blind, 0, false, false, true));
            }
            if (slow > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slow, 1, false, false, true));
            }
        }
    }

    /**
     * Whether the wave reaches feet at {@code world}: in the font, below {@code height} over its floor, and not on the
     * tower stair (its treads fill the ring round the well, so anyone there above the floor stands on a step).
     */
    static boolean caught(DungeonPlan plan, Vec3 world, int height) {
        Vec3 local = plan.site().local(world);
        double dx = local.x - FONT_X;
        double dz = local.z - FONT_Z;
        double feet = local.y - (FONT_FLOOR + 1);
        if (dx * dx + dz * dz > FONT_RADIUS * FONT_RADIUS || feet <= -0.5 || feet >= height - 0.01) {
            return false;
        }
        double sx = local.x - TOWER_STAIR.getX();
        double sz = local.z - TOWER_STAIR.getZ();
        double stair = TOWER_RADIUS - 0.5;
        return feet < 0.5 || sx * sx + sz * sz > stair * stair;
    }

    // ------------------------------------------------------------------ the bell

    private void bell(DungeonContext c) {
        int phase = Math.round(c.value("arena.phase"));
        if (lastPhase == 1 && phase == 2) {
            VeilBell.strike(c.level(), c.plan());
        }
        lastPhase = phase;
    }
}
