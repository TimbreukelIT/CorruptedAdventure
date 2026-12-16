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
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Whether every step a module meant to build is still a step once the whole plan is built: each element's treads (a
 * {@link Role#STAIR} stair or bottom slab) emitted on their own, against the roles of the chunk that writes them after
 * all role passes. A tread can be taken by another element (its rock or its build of a higher priority), turned, bent
 * into a corner by the connect pass, left without head room, or set so that the next step up is a full block higher.
 * Over a tread, what no element put (the world's own block, unknown here) and a mechanism's blocks count as free.
 */
public final class StairAudit {
    /** Free blocks a player needs over a tread to stand on it. */
    public static final int HEADROOM = 2;

    public enum Kind {
        /** Something else stands where the tread was meant. */
        CUT,
        /** Still a stair, facing another way. */
        TURNED,
        /** The connect pass made it an inner or outer corner. */
        CORNER,
        /**
         * Fewer than {@link #HEADROOM} free blocks above, or none over the head of whoever steps up onto it from below
         * (half a block up, a body of 1.8 needs the third block over the step before free).
         */
        LOW,
        /** Up the stair, the block ahead is a full block higher than the tread's top: a jump. */
        JUMP
    }

    public record Finding(Kind kind, String element, BlockPos local, String detail) {
        @Override
        public String toString() {
            return kind + " " + element + " at " + local.toShortString() + (detail.isEmpty() ? "" : ": " + detail);
        }
    }

    private StairAudit() {
    }

    /** Everything wrong with the plan's treads, in element order. */
    public static List<Finding> audit(DungeonPlan plan) {
        Map<Long, RoleBuffer> chunks = new HashMap<>();
        Map<String, Recorder> recorded = new HashMap<>();
        List<Finding> findings = new ArrayList<>();
        for (Element element : plan.elements()) {
            Recorder own = recorded.computeIfAbsent(element.id(), id -> Recorder.of(plan, element));
            for (Long2ObjectOpenHashMap.Entry<Voxel> e : own.voxels.long2ObjectEntrySet()) {
                Voxel meant = e.getValue();
                if (!RoleBuffer.isTread(meant)) {
                    continue;
                }
                BlockPos at = BlockPos.of(e.getLongKey());
                RoleBuffer b = chunk(plan, chunks, at);
                if (b == null) {
                    continue;
                }
                Voxel built = b.get(at.getX(), at.getY(), at.getZ());
                if (built.role() != Role.STAIR || built.form() != meant.form()) {
                    findings.add(new Finding(Kind.CUT, element.id(), at, built.role() + "/" + built.form() + " by "
                            + culprit(plan, element, at, recorded)));
                    continue;
                }
                if (built.facing() != meant.facing()) {
                    findings.add(new Finding(Kind.TURNED, element.id(), at, meant.facing() + " -> " + built.facing()));
                }
                int shape = b.links(at.getX(), at.getY(), at.getZ()) & 7;
                if (meant.form() == Form.STAIR && shape != ConnectPass.STRAIGHT) {
                    findings.add(new Finding(Kind.CORNER, element.id(), at, "shape " + shape));
                }
                int free = 0;
                while (free < HEADROOM && free(plan, chunks, at.above(free + 1))) {
                    free++;
                }
                if (free < HEADROOM) {
                    Voxel over = voxel(plan, chunks, at.above(free + 1));
                    findings.add(new Finding(Kind.LOW, element.id(), at, free + " free, then " + over.role() + "/"
                            + over.form()));
                }
                if (meant.form() == Form.STAIR) {
                    Direction back = built.facing().getOpposite();
                    BlockPos from = at.relative(back);
                    if (!voxel(plan, chunks, from.below()).role().open() && free(plan, chunks, from)
                            && free(plan, chunks, from.above()) && !free(plan, chunks, from.above(2))) {
                        findings.add(new Finding(Kind.LOW, element.id(), at, "no head room to step up from the " + back));
                    }
                }
                if (meant.form() == Form.STAIR && meant.facing().getAxis().isHorizontal()) {
                    Direction up = built.facing();
                    Voxel ahead = voxel(plan, chunks, at.relative(up).above());
                    boolean jump = ahead.isFullSolid() || ahead.form() == Form.SLAB_TOP || ahead.form() == Form.STAIR_TOP
                            || ahead.form() == Form.STAIR && ahead.role().solid() && ahead.facing() == up.getOpposite();
                    if (jump && open(voxel(plan, chunks, at.relative(up).above(2)))) {
                        findings.add(new Finding(Kind.JUMP, element.id(), at, "ahead " + ahead.role() + "/" + ahead.form()));
                    }
                }
            }
        }
        return findings;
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

    private static boolean free(DungeonPlan plan, Map<Long, RoleBuffer> chunks, BlockPos at) {
        return open(voxel(plan, chunks, at)) || opens(plan, at);
    }

    /** A mechanism's block: a grille, a door or a floor that gives way is gone when one has to pass. */
    private static boolean opens(DungeonPlan plan, BlockPos at) {
        return plan.mechanisms().stream().anyMatch(m -> m.box().isInside(at));
    }

    /** Nothing in the way of a body: open roles, and what no element put (the world's own block, unknown here). */
    private static boolean open(Voxel v) {
        return v.role().open() || v.role() == Role.KEEP;
    }

    /** The other element that took the tread: the highest whose rock or build is there, its priority beside it. */
    private static String culprit(DungeonPlan plan, Element own, BlockPos at, Map<String, Recorder> recorded) {
        String best = "a pass";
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

    private static Voxel voxel(DungeonPlan plan, Map<Long, RoleBuffer> chunks, BlockPos at) {
        RoleBuffer b = chunk(plan, chunks, at);
        return b == null ? Voxel.KEEP : b.get(at.getX(), at.getY(), at.getZ());
    }

    private static RoleBuffer chunk(DungeonPlan plan, Map<Long, RoleBuffer> chunks, BlockPos local) {
        BlockPos world = plan.site().world(local.getX(), local.getY(), local.getZ());
        long key = ChunkPos.asLong(SectionPos.blockToSectionCoord(world.getX()), SectionPos.blockToSectionCoord(world.getZ()));
        if (!chunks.containsKey(key)) {
            chunks.put(key, DungeonBuilder.roles(plan, new ChunkPos(key)));
        }
        return chunks.get(key);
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
