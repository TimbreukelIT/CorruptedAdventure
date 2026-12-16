package nl.timtoys.corruptedadventure.dungeon.gen;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Whether every step a module meant to build is still a step once the whole plan is built: each element's steps emitted
 * on their own (a {@link Role#STAIR} stair or bottom slab, and the full block that is every other step of a flight of
 * slabs), against what stands there afterwards ({@link Site}). A step can be taken by another element (its rock or its
 * build of a higher priority), turned, bent into a corner by the connect pass, left without head room, or set so that
 * the way on or off it is a full block's climb.
 *
 * <p>What stands there is one of three things. The plan's own roles alone ({@link #audit(DungeonPlan)}): what no
 * element put is unknown and counts as free and as a floor (the stair showcase in the studio's void). The roles with
 * what the temple and the land put round them ({@link #audit(DungeonPlan, Around)}). Or the blocks of a world the
 * dungeon was built in ({@link BlockSite}), which sees everything: the temple's masonry, the land, the furniture and
 * what grew there since.
 *
 * <p>Heights are counted in half blocks: {@code 2y} is the bottom of layer {@code y}, {@code 2y + 1} its middle. A body
 * needs {@value #HEADROOM} blocks over the surface it stands on, and whoever steps half a block up needs them over the
 * higher surface while still over the lower one: the third block over a floor before a step.
 */
public final class StairAudit {
    /** Free blocks a player needs over the surface of a step to stand on it. */
    public static final int HEADROOM = 2;
    private static final int BODY = 2 * HEADROOM;
    /** How far down a finding's line looks for the ground ahead of a stair, in half blocks. */
    private static final int DEEP = 8;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    public enum Kind {
        /** Something else stands where the step was meant. */
        CUT,
        /** Still a stair, facing another way. */
        TURNED,
        /** The connect pass made it an inner or outer corner. */
        CORNER,
        /**
         * Fewer than {@link #HEADROOM} free blocks over its surface, or none over the head of whoever steps half a
         * block up onto it or on from it (a body of 1.8 needs the third block over the lower of the two free).
         */
        LOW,
        /**
         * No way on or off without a jump: nothing within half a block of the step's height lies beside it to come
         * from or go to. Up a stair block that is a block ahead a full block higher, or a top step over a fall.
         */
        JUMP
    }

    public record Finding(Kind kind, String element, BlockPos local, String detail) {
        @Override
        public String toString() {
            return kind + " " + element + " at " + local.toShortString() + (detail.isEmpty() ? "" : ": " + detail);
        }
    }

    /** What stands at a plan-local position once everything is built. */
    public interface Site {
        /**
         * As a voxel: its role says whether a body passes ({@link Role#open()}) and its form how high it stands.
         * {@link Voxel#KEEP} for what is not known: free to pass, and a floor wherever one is looked for.
         */
        Voxel at(BlockPos local);

        /** Whether the site reaches this position at all; a step outside it is not looked at. */
        default boolean covers(BlockPos local) {
            return true;
        }

        /** Whether the stair there is an inner or outer corner. */
        default boolean bent(BlockPos local) {
            return false;
        }

        /** What stands there, for a finding's line. */
        default String name(BlockPos local) {
            Voxel v = at(local);
            return v.role() + "/" + v.form();
        }
    }

    /** What stands where the plan's elements put nothing (and where they only ask for rock): the temple and the land. */
    @FunctionalInterface
    public interface Around {
        Voxel at(BlockPos local);
    }

    private StairAudit() {
    }

    /** Everything wrong with the plan's steps against its own roles alone, in element order. */
    public static List<Finding> audit(DungeonPlan plan) {
        return audit(plan, new Roles(plan, null));
    }

    /** Everything wrong with the plan's steps once it stands in {@code around}: the temple's blocks and the land. */
    public static List<Finding> audit(DungeonPlan plan, Around around) {
        return audit(plan, new Roles(plan, around));
    }

    /** Everything wrong with the plan's steps as they stand on {@code site}, in element order. */
    public static List<Finding> audit(DungeonPlan plan, Site site) {
        return new Run(plan, site).findings();
    }

    /** Every tread the plan's elements mean to build, by local position (the last element's where two meant one). */
    public static Map<BlockPos, Voxel> treads(DungeonPlan plan) {
        Map<BlockPos, Voxel> treads = new HashMap<>();
        for (Element element : plan.elements()) {
            for (Long2ObjectOpenHashMap.Entry<Voxel> e : Recorder.of(plan, element).voxels.long2ObjectEntrySet()) {
                if (RoleBuffer.isTread(e.getValue())) {
                    treads.put(BlockPos.of(e.getLongKey()), e.getValue());
                }
            }
        }
        return treads;
    }

    /** The problems as lines (empty = every step stands, faces its way, is straight unless meant and can be climbed). */
    public static List<String> problems(DungeonPlan plan) {
        return audit(plan).stream().map(Finding::toString).toList();
    }

    /** {@link #problems(DungeonPlan)} with the temple and the land round the dungeon. */
    public static List<String> problems(DungeonPlan plan, Around around) {
        return audit(plan, around).stream().map(Finding::toString).toList();
    }

    /** One step an element meant: its block, and the element's own voxel there. */
    private record Step(Element element, BlockPos at, Voxel meant) {
        boolean stair() {
            return meant.form() == Form.STAIR;
        }

        /** The surface one comes onto it by from below, in half blocks. */
        int entry() {
            return 2 * at.getY() + (meant.form() == Form.FULL ? 2 : 1);
        }

        /** The surface one leaves it by going up. */
        int exit() {
            return 2 * at.getY() + (meant.form() == Form.SLAB ? 1 : 2);
        }
    }

    /** One audit: the plan's steps against one site. */
    private static final class Run {
        private final DungeonPlan plan;
        private final Site site;
        private final Map<String, Recorder> recorded = new HashMap<>();
        /** Every step an element meant, and by position the ones that stand. */
        private final List<Step> meant = new ArrayList<>();
        private final Map<BlockPos, Step> steps = new LinkedHashMap<>();
        private final List<Finding> findings = new ArrayList<>();

        Run(DungeonPlan plan, Site site) {
            this.plan = plan;
            this.site = site;
            for (Element element : plan.elements()) {
                Recorder own = recorded.computeIfAbsent(element.id(), id -> Recorder.of(plan, element));
                for (Long2ObjectOpenHashMap.Entry<Voxel> e : own.voxels.long2ObjectEntrySet()) {
                    BlockPos at = BlockPos.of(e.getLongKey());
                    if (RoleBuffer.isTread(e.getValue()) || own.isFullStep(at)) {
                        meant.add(new Step(element, at, e.getValue()));
                    }
                }
            }
        }

        List<Finding> findings() {
            for (Step step : meant) {
                if (stands(step)) {
                    // Where two elements meant a step, the one that was built as it was meant says how it is walked.
                    steps.merge(step.at(), step, (first, second) -> asMeant(first) ? first : second);
                }
            }
            for (Step step : steps.values()) {
                headroom(step);
                transitions(step);
            }
            ways();
            // In element order, as the plan lists them.
            Map<String, Integer> order = new HashMap<>();
            for (Element element : plan.elements()) {
                order.putIfAbsent(element.id(), order.size());
            }
            List<Finding> sorted = new ArrayList<>(findings);
            sorted.sort(Comparator.<Finding>comparingInt(f -> order.get(f.element())).thenComparing(Finding::local));
            return sorted;
        }

        private boolean asMeant(Step step) {
            return !step.stair() || site.at(step.at()).facing() == step.meant().facing();
        }

        /** Whether the step is there at all, as it was meant; else a finding. */
        private boolean stands(Step step) {
            BlockPos at = step.at();
            Voxel meant = step.meant();
            if (!site.covers(at)) {
                return false;
            }
            Voxel built = site.at(at);
            boolean there = meant.form() == Form.FULL ? built.isFullSolid()
                    : built.role() == Role.STAIR && built.form() == meant.form();
            if (!there) {
                add(Kind.CUT, step, site.name(at) + " by " + culprit(step));
                return false;
            }
            if (step.stair()) {
                if (built.facing() != meant.facing()) {
                    add(Kind.TURNED, step, meant.facing() + " -> " + built.facing());
                }
                if (site.bent(at)) {
                    add(Kind.CORNER, step, "a corner");
                }
            }
            return true;
        }

        /** {@link #HEADROOM} blocks free over the step's highest surface. */
        private void headroom(Step step) {
            BlockPos at = step.at();
            int from = step.exit();
            int blocked = blocked(at.getX(), from, from + BODY, at.getZ());
            if (blocked != Integer.MAX_VALUE) {
                add(Kind.LOW, step, (blocked - from) / 2.0 + " free, then " + name(at.getX(), blocked, at.getZ()));
            }
        }

        /**
         * Half a block up or down to every place beside the step one can stand on: the lower of the two needs the body's
         * height free over the higher surface too.
         */
        private void transitions(Step step) {
            BlockPos at = step.at();
            for (Direction side : SIDES) {
                BlockPos beside = at.relative(side);
                int[] own = surfaces(step, side);
                for (int theirs : surfaces(beside)) {
                    if (contains(own, theirs)) {
                        continue;
                    }
                    if (contains(own, theirs + 1)) {
                        int blocked = blocked(beside.getX(), theirs + BODY, theirs + 1 + BODY, beside.getZ());
                        if (blocked != Integer.MAX_VALUE) {
                            add(Kind.LOW, step, "no head room to step up from the " + side + ": "
                                    + name(beside.getX(), blocked, beside.getZ()));
                        }
                    } else if (contains(own, theirs - 1) && !steps.containsKey(carrier(beside, theirs))) {
                        // Onto another step, that step says so itself.
                        int blocked = blocked(at.getX(), theirs - 1 + BODY, theirs + BODY, at.getZ());
                        if (blocked != Integer.MAX_VALUE) {
                            add(Kind.LOW, step, "no head room to step on up to the " + side + ": "
                                    + name(at.getX(), blocked, at.getZ()));
                        }
                    }
                }
            }
        }

        /**
         * The surfaces of a step one can come onto or leave at this side. A stair block is entered at its low half from
         * behind and left from its high one ahead; from beside both, but the low half (half a block deep) only where a
         * body (0.6 wide) can hang over behind the stair: with a wall there it meets the high half, a full block up.
         */
        private int[] surfaces(Step step, Direction side) {
            if (!step.stair()) {
                return new int[]{step.entry()};
            }
            Direction up = step.meant().facing();
            if (side == up) {
                return new int[]{step.exit()};
            }
            if (side == up.getOpposite()) {
                return new int[]{step.entry()};
            }
            BlockPos behind = step.at().relative(up.getOpposite());
            boolean low = blocked(behind.getX(), step.entry(), step.entry() + BODY, behind.getZ()) == Integer.MAX_VALUE;
            return low ? new int[]{step.entry(), step.exit()} : new int[]{step.exit()};
        }

        /**
         * Every step, all its blocks side by side taken as one, has a way on from at most half a block lower and a way
         * off to at most half a block higher (level counts for both; a stair block is entered at its low half and left
         * from its high one). Off a stair block half a block up only onto a next step: a kerb beside it is not where
         * the flight goes on.
         */
        private void ways() {
            Set<BlockPos> seen = new HashSet<>();
            for (BlockPos start : steps.keySet()) {
                if (!seen.add(start)) {
                    continue;
                }
                Step first = steps.get(start);
                List<Step> group = new ArrayList<>();
                ArrayDeque<BlockPos> queue = new ArrayDeque<>();
                queue.add(start);
                Set<BlockPos> members = new HashSet<>();
                members.add(start);
                while (!queue.isEmpty()) {
                    BlockPos at = queue.poll();
                    group.add(steps.get(at));
                    for (Direction side : SIDES) {
                        BlockPos next = at.relative(side);
                        Step other = steps.get(next);
                        if (other != null && other.element() == first.element()
                                && other.meant().equals(first.meant()) && seen.add(next)) {
                            members.add(next);
                            queue.add(next);
                        }
                    }
                }
                boolean on = false;
                boolean off = false;
                for (Step step : group) {
                    for (Direction side : SIDES) {
                        BlockPos beside = step.at().relative(side);
                        if (members.contains(beside)) {
                            continue;
                        }
                        boolean ahead = step.stair() && side == step.meant().facing();
                        boolean behind = step.stair() && side == step.meant().facing().getOpposite();
                        if (unknown(beside)) {
                            on |= !ahead;
                            off |= !behind;
                            continue;
                        }
                        int[] own = surfaces(step, side);
                        for (int theirs : surfaces(beside)) {
                            // On from level or half a block lower, off to level or half a block higher.
                            on |= !ahead && (contains(own, theirs + 1) || theirs == step.entry() && contains(own, theirs));
                            off |= !behind && (theirs == step.exit() || theirs == step.exit() + 1
                                    && (!step.stair() || steps.containsKey(carrier(beside, theirs))));
                        }
                    }
                }
                Step named = group.stream().min((a, b) -> a.at().compareTo(b.at())).orElseThrow();
                String size = group.size() == 1 ? "" : " (a step of " + group.size() + " blocks)";
                if (!on) {
                    add(Kind.JUMP, named, "no way on from below without a jump" + size);
                }
                if (!off) {
                    add(Kind.JUMP, named, "no way off at the top without a jump" + size + ahead(named));
                }
            }
        }

        /** What a stair block runs up against or out over, for a finding's line. */
        private String ahead(Step step) {
            if (!step.stair()) {
                return "";
            }
            BlockPos ahead = step.at().relative(step.meant().facing());
            int wall = blocked(ahead.getX(), step.exit(), step.exit() + BODY, ahead.getZ());
            if (wall != Integer.MAX_VALUE) {
                return ": ahead " + name(ahead.getX(), wall, ahead.getZ());
            }
            for (int half = step.exit() - 1; half >= step.exit() - DEEP; half--) {
                if (filled(ahead.getX(), half, ahead.getZ())) {
                    return ": ahead " + (step.exit() - 1 - half) / 2.0 + " down";
                }
            }
            return ": ahead a fall";
        }

        /** The surfaces in the column of {@code beside} within a block of its layer that a body can stand on. */
        private List<Integer> surfaces(BlockPos beside) {
            List<Integer> found = new ArrayList<>(3);
            for (int dy = -1; dy <= 1; dy++) {
                BlockPos block = beside.above(dy);
                Voxel v = site.at(block);
                if (!carries(v)) {
                    continue;
                }
                int base = 2 * block.getY();
                if (v.form() == Form.SLAB) {
                    addStanding(found, block, base + 1, base + 1);
                } else if (v.form() == Form.STAIR && v.facing().getAxis().isHorizontal()) {
                    // The low half's own high half fills the rest of its layer: count the room from the layer above.
                    addStanding(found, block, base + 1, base + 2);
                    addStanding(found, block, base + 2, base + 2);
                } else {
                    addStanding(found, block, base + 2, base + 2);
                }
            }
            return found;
        }

        private void addStanding(List<Integer> found, BlockPos block, int surface, int from) {
            if (blocked(block.getX(), from, surface + BODY, block.getZ()) == Integer.MAX_VALUE && !found.contains(surface)) {
                found.add(surface);
            }
        }

        /** The block whose top is the surface {@code surface} in the column of {@code beside}. */
        private BlockPos carrier(BlockPos beside, int surface) {
            return new BlockPos(beside.getX(), Math.floorDiv(surface - 1, 2), beside.getZ());
        }

        /** Whether nothing is known of the column beside a step at its height: it may hold a floor to come from or go to. */
        private boolean unknown(BlockPos beside) {
            for (int dy = -1; dy <= 1; dy++) {
                if (site.at(beside.above(dy)).role() == Role.KEEP) {
                    return true;
                }
            }
            return false;
        }

        /** The first filled half block of a column from {@code from} to below {@code to}, or {@link Integer#MAX_VALUE}. */
        private int blocked(int x, int from, int to, int z) {
            for (int half = from; half < to; half++) {
                if (filled(x, half, z)) {
                    return half;
                }
            }
            return Integer.MAX_VALUE;
        }

        /** Whether a body cannot be in this half block. */
        private boolean filled(int x, int half, int z) {
            BlockPos at = new BlockPos(x, Math.floorDiv(half, 2), z);
            if (opens(at)) {
                return false;
            }
            boolean upper = (half & 1) == 1;
            Voxel v = site.at(at);
            if (passes(v)) {
                if (upper) {
                    return false;
                }
                // A wall or a fence stands half a block into the layer above it.
                Voxel below = site.at(at.below());
                return !passes(below) && (below.form() == Form.WALL || below.form() == Form.FENCE) && !opens(at.below());
            }
            return switch (v.form()) {
                case SLAB -> !upper;
                case SLAB_TOP -> upper;
                default -> true;
            };
        }

        private String name(int x, int half, int z) {
            BlockPos at = new BlockPos(x, Math.floorDiv(half, 2), z);
            return site.name(passes(site.at(at)) ? at.below() : at) + " at y " + Math.floorDiv(half, 2);
        }

        /**
         * A block that moves: a grille or a door (a swap) or a floor that gives way is gone when one has to pass. Not a
         * lever's or a lamp mechanism's box: nothing in those ever moves out of the way.
         */
        private boolean opens(BlockPos at) {
            for (int i = 0; i < plan.mechanisms().size(); i++) {
                MechanismSpec m = plan.mechanisms().get(i);
                if ((m.type().equals("swap") || m.type().equals("crumble")) && m.box().isInside(at)) {
                    return true;
                }
            }
            return false;
        }

        private void add(Kind kind, Step step, String detail) {
            findings.add(new Finding(kind, step.element().id(), step.at(), detail));
        }

        /** The other element that took the step: the highest whose rock or build is there, its priority beside it. */
        private String culprit(Step step) {
            BlockPos at = step.at();
            Element own = step.element();
            String best = "a pass, the temple or the land";
            int top = -1;
            for (Element other : plan.elements()) {
                if (other == own || !other.extent().isInside(at)) {
                    continue;
                }
                Recorder r = recorded.computeIfAbsent(other.id(), id -> Recorder.of(plan, other));
                int p = -1;
                String how = null;
                if (r.voxels.containsKey(at.asLong())) {
                    p = r.priorities.get(at.asLong());
                    how = "build";
                }
                if (other.shape().contains(at.getX(), at.getY(), at.getZ()) && other.priority() > p) {
                    p = other.priority();
                    how = "rock";
                }
                if (how != null && p >= top) {
                    top = p;
                    best = other.id() + " (" + how + " " + p + " vs " + own.priority() + ")";
                }
            }
            return best;
        }
    }

    /** Nothing in the way of a body: open roles (a lantern is not: it hangs or stands in the way), fluid, and the unknown. */
    private static boolean passes(Voxel v) {
        return switch (v.role()) {
            case LIGHT -> v.facing().getAxis().isHorizontal();
            case KEEP, FLUID -> true;
            default -> v.role().open() || v.form() == Form.CARPET;
        };
    }

    /** Something to stand on: not a wall or fence's top, a carpet or anything a body passes. */
    private static boolean carries(Voxel v) {
        return !passes(v) && v.form() != Form.WALL && v.form() != Form.FENCE;
    }

    private static boolean contains(int[] values, int value) {
        for (int v : values) {
            if (v == value) {
                return true;
            }
        }
        return false;
    }

    /** The plan's roles per chunk as the generator has them, with what stands round them where they say nothing. */
    private static final class Roles implements Site {
        private final DungeonPlan plan;
        @Nullable
        private final Around around;
        private final Map<Long, RoleBuffer> chunks = new HashMap<>();

        Roles(DungeonPlan plan, @Nullable Around around) {
            this.plan = plan;
            this.around = around;
        }

        @Override
        public Voxel at(BlockPos local) {
            RoleBuffer b = chunk(local);
            Voxel v = b == null ? Voxel.KEEP : b.get(local.getX(), local.getY(), local.getZ());
            if (v.role() != Role.KEEP && v.role() != Role.SHELL) {
                return v;
            }
            // The shell is only written under the ground, where the land left a hole: the land says what is there, and
            // without it nothing is known.
            return around != null ? around.at(local) : Voxel.KEEP;
        }

        @Override
        public boolean covers(BlockPos local) {
            return chunk(local) != null;
        }

        @Override
        public boolean bent(BlockPos local) {
            RoleBuffer b = chunk(local);
            return b != null && (b.links(local.getX(), local.getY(), local.getZ()) & 7) != ConnectPass.STRAIGHT;
        }

        @Nullable
        private RoleBuffer chunk(BlockPos local) {
            BlockPos world = plan.site().world(local.getX(), local.getY(), local.getZ());
            long key = ChunkPos.asLong(SectionPos.blockToSectionCoord(world.getX()), SectionPos.blockToSectionCoord(world.getZ()));
            if (!chunks.containsKey(key)) {
                chunks.put(key, DungeonBuilder.roles(plan, new ChunkPos(key)));
            }
            return chunks.get(key);
        }
    }

    /** One element emitted on its own, over the whole of its module, keeping its own priorities. */
    private static final class Recorder implements RoleBuffer.Sink {
        final Long2ObjectOpenHashMap<Voxel> voxels = new Long2ObjectOpenHashMap<>();
        final Long2IntOpenHashMap priorities = new Long2IntOpenHashMap();

        static Recorder of(DungeonPlan plan, Element element) {
            Recorder r = new Recorder();
            BoundingBox area = element.module().bounds().inflatedBy(1);
            element.module().emit(r, new ModuleContext(plan, area, element.priority()));
            return r;
        }

        /**
         * A full block of the stair's own stone that the element left free above: every other step of a flight of
         * slabs, or a landing (the masonry under a flight has a step on it, a kerb its wall).
         */
        boolean isFullStep(BlockPos at) {
            Voxel v = get(at.getX(), at.getY(), at.getZ());
            return v.role() == Role.STAIR && v.form() == Form.FULL && passes(get(at.getX(), at.getY() + 1, at.getZ()));
        }

        @Override
        public void put(int x, int y, int z, Voxel v, int priority) {
            long key = BlockPos.asLong(x, y, z);
            if (!priorities.containsKey(key) || RoleBuffer.replaces(voxels.get(key), priorities.get(key), v, priority)) {
                voxels.put(key, v);
                priorities.put(key, priority);
            }
        }

        @Override
        public Voxel get(int x, int y, int z) {
            Voxel v = voxels.get(BlockPos.asLong(x, y, z));
            return v == null ? Voxel.KEEP : v;
        }
    }
}
