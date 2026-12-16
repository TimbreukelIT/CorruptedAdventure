package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.dev.DevPlans;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StairAuditTest {
    @Test
    void theSampleAndTheShowcaseKeepEveryStep() {
        assertEquals(List.of(), StairAudit.problems(SamplePlans.sample()));
        assertEquals(List.of(), StairAudit.problems(DevPlans.stairs()));
    }

    @Test
    void findsACutStepALowOneAJumpAndATurnedOne() {
        BoundingBox room = new BoundingBox(0, 0, 0, 12, 6, 4);
        Module flights = new Module() {
            @Override
            public BoundingBox bounds() {
                return room;
            }

            @Override
            public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
                FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
                s.fill(0, 0, 0, 12, 0, 4, Voxel.of(Role.FLOOR), 0);
                s.fill(0, 1, 0, 12, 5, 4, Voxel.AIR, 0);
                // One column early: the step up out of it is a full block.
                s.put(1, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.fill(2, 1, 1, 2, 2, 1, Voxel.of(Role.FLOOR), 0);
                // Under a beam, onto an upper floor.
                s.put(5, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(5, 3, 1, Role.CEILING);
                s.put(6, 1, 1, Role.FLOOR);
                // A beam over the floor before it: no room to step up.
                s.put(3, 1, 3, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(2, 3, 3, Role.CEILING);
                s.put(4, 1, 3, Role.FLOOR);
                // Where the other element walls up.
                s.put(8, 1, 2, Role.STAIR, Form.STAIR, Direction.EAST);
                // Where the other element faces it back.
                s.put(11, 1, 2, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(12, 1, 2, Role.FLOOR);
            }
        };
        Module other = new Module() {
            @Override
            public BoundingBox bounds() {
                return room;
            }

            @Override
            public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
                FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
                s.put(8, 1, 2, Role.WALL);
                s.put(11, 1, 2, Role.STAIR, Form.STAIR, Direction.WEST);
            }
        };
        DungeonPlan plan = plan(room, List.of(
                new Element("flights", "stairs", new Shape.Box(room), flights, 10, false),
                new Element("other", "stairs", new Shape.Box(new BoundingBox(8, 1, 2, 11, 1, 2)), other, 20, false)));

        assertEquals(Set.of("JUMP 1 1", "LOW 5 1", "LOW 3 3", "CUT 8 2", "TURNED 11 2"), found(StairAudit.audit(plan)));
    }

    /**
     * What the roles alone do not show: a step that leads nowhere, a lantern in the way, a landing beside a flight under
     * a low ceiling, a first step met from its side against a wall, and a slab left without its next step.
     */
    @Test
    void findsAStepToNowhereALanternInTheWayAndALowLandingBesideAFlight() {
        BoundingBox room = new BoundingBox(0, 0, 0, 16, 6, 4);
        Module flights = new Module() {
            @Override
            public BoundingBox bounds() {
                return room;
            }

            @Override
            public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
                FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
                s.fill(0, 0, 0, 16, 0, 4, Voxel.of(Role.FLOOR), 0);
                s.fill(0, 1, 0, 16, 5, 4, Voxel.AIR, 0);
                s.fill(0, 6, 0, 16, 6, 4, Voxel.of(Role.CEILING), 0);
                // A step with nothing at its top to step off onto.
                s.put(1, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                // Two steps up to a floor; a lantern hangs three blocks over the first, where the head goes on the second.
                s.put(4, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(5, 2, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.fill(6, 1, 1, 6, 2, 1, Voxel.of(Role.FLOOR), 0);
                s.put(4, 5, 1, Role.CEILING);
                s.put(4, 4, 1, Voxel.of(Role.LIGHT));
                // The floor beside a step, under a beam two blocks up: nobody steps onto it from that side.
                s.put(9, 1, 2, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(10, 1, 2, Role.FLOOR);
                s.put(9, 3, 3, Role.CEILING);
                // A first step facing south with a wall behind it: from the floor beside it only its high half is met.
                s.put(13, 1, 2, Role.STAIR, Form.STAIR, Direction.SOUTH);
                s.fill(13, 1, 1, 13, 3, 1, Voxel.of(Role.WALL), 0);
                s.put(13, 1, 3, Role.FLOOR);
                // A slab with a full block as its next step, and one with the floor a block and a half up.
                s.put(15, 1, 0, Role.STAIR, Form.SLAB, Direction.UP);
                s.put(16, 1, 0, Role.STAIR);
                s.put(15, 1, 2, Role.STAIR, Form.SLAB, Direction.UP);
                s.fill(16, 1, 2, 16, 2, 2, Voxel.of(Role.FLOOR), 0);
            }
        };
        DungeonPlan plan = plan(room, List.of(new Element("flights", "stairs", new Shape.Box(room), flights, 10, false)));

        assertEquals(Set.of("JUMP 1 1", "LOW 5 1", "LOW 9 2", "JUMP 13 2", "JUMP 15 2"), found(StairAudit.audit(plan)));
    }

    /** Head room and a way off are measured against what stands round the dungeon, where its own roles say nothing. */
    @Test
    void seesTheTempleAndTheLandRoundTheDungeon() {
        BoundingBox room = new BoundingBox(0, 0, 0, 8, 4, 2);
        Module flights = new Module() {
            @Override
            public BoundingBox bounds() {
                return room;
            }

            @Override
            public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
                FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
                s.fill(0, 0, 0, 8, 0, 2, Voxel.of(Role.FLOOR), 0);
                // Three steps, nothing of its own over or beyond them.
                s.put(1, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(4, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(7, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
            }
        };
        // Its rock is the floor alone: what stands over that is not the dungeon's.
        DungeonPlan plan = plan(room, List.of(new Element("flights", "stairs",
                new Shape.Box(new BoundingBox(0, 0, 0, 8, 0, 2)), flights, 10, false)));
        Voxel stone = Voxel.of(Role.WALL);
        // The temple: a floor level with the first step's top and a vault two blocks over it, a floor a block too high
        // behind the second, nothing behind the third.
        StairAudit.Around temple = p -> p.getX() == 2 && p.getY() == 1 || p.getX() == 1 && p.getY() == 3
                || p.getX() == 5 && p.getY() <= 2 ? stone : Voxel.AIR;

        assertEquals(Set.of(), found(StairAudit.audit(plan)), "the roles alone: what is not known counts as free");
        assertEquals(Set.of("LOW 1 1", "JUMP 4 1", "JUMP 7 1"), found(StairAudit.audit(plan, temple)));
    }

    /** A block of a world as the audit reads it. */
    @Test
    void readsBlocksAsABodyMeetsThem() {
        assertEquals(Voxel.of(Role.STAIR, Form.STAIR, Direction.WEST), BlockSite.voxel(Blocks.STONE_BRICK_STAIRS
                .defaultBlockState().setValue(StairBlock.FACING, Direction.WEST)));
        assertEquals(Form.STAIR_TOP, BlockSite.voxel(Blocks.STONE_BRICK_STAIRS.defaultBlockState()
                .setValue(StairBlock.HALF, Half.TOP)).form());
        assertEquals(Voxel.of(Role.STAIR, Form.SLAB), BlockSite.voxel(Blocks.STONE_BRICK_SLAB.defaultBlockState()));
        assertEquals(Voxel.of(Role.WALL), BlockSite.voxel(Blocks.STONE_BRICK_SLAB.defaultBlockState()
                .setValue(SlabBlock.TYPE, SlabType.DOUBLE)));
        assertEquals(Voxel.of(Role.WALL), BlockSite.voxel(Blocks.STONE.defaultBlockState()));
        assertEquals(Voxel.of(Role.RAIL, Form.WALL), BlockSite.voxel(Blocks.COBBLESTONE_WALL.defaultBlockState()));
        assertEquals(Voxel.of(Role.RAIL, Form.PANE), BlockSite.voxel(Blocks.IRON_BARS.defaultBlockState()));
        // Nothing to bump into: air, a torch, a plant, a carpet.
        for (Block open : List.of(Blocks.AIR, Blocks.SOUL_WALL_TORCH, Blocks.DEAD_BUSH, Blocks.COBWEB, Blocks.MOSS_CARPET)) {
            assertEquals(Voxel.AIR, BlockSite.voxel(open.defaultBlockState()), open.toString());
        }
        // In the way, and not a full block: a lantern, a chest.
        for (Block thing : List.of(Blocks.SOUL_LANTERN, Blocks.CHEST)) {
            assertEquals(Voxel.of(Role.MECHANISM), BlockSite.voxel(thing.defaultBlockState()), thing.toString());
        }
    }

    private static DungeonPlan plan(BoundingBox room, List<Element> elements) {
        DungeonPlan base = DevPlans.stairs();
        return new DungeonPlan(base.version(), base.kind(), base.site(), room.inflatedBy(2), elements,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());
    }

    private static Set<String> found(List<StairAudit.Finding> findings) {
        return findings.stream().filter(f -> f.element().equals("flights"))
                .map(f -> f.kind() + " " + f.local().getX() + " " + f.local().getZ())
                .collect(Collectors.toSet());
    }
}
