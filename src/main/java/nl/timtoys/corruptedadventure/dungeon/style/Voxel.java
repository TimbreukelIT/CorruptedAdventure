package nl.timtoys.corruptedadventure.dungeon.style;

import net.minecraft.core.Direction;

/**
 * One block of a dungeon before it has a material: what it is for, its shape, and the way it faces (a stair climbs
 * towards {@code facing}, a pillar runs along its axis, a light hangs from above when it faces down). Connections of
 * walls, panes and fences are worked out from the neighbours when it is written. Use {@link #of}: it hands out shared
 * instances, so putting voxels allocates nothing.
 */
public record Voxel(Role role, Form form, Direction facing) {
    private static final Role[] ROLES = Role.values();
    private static final Form[] FORMS = Form.values();
    private static final Direction[] FACINGS = Direction.values();
    private static final Voxel[] SHARED = new Voxel[1 << 12];

    static {
        for (Role role : ROLES) {
            for (Form form : FORMS) {
                for (Direction facing : FACINGS) {
                    SHARED[pack(role, form, facing)] = new Voxel(role, form, facing);
                }
            }
        }
    }

    public static final Voxel AIR = of(Role.AIR);
    public static final Voxel KEEP = of(Role.KEEP);

    /** A full block facing up: upright for a block with an axis; for a light, "find something to hang on". */
    public static Voxel of(Role role) {
        return of(role, Form.FULL, Direction.UP);
    }

    public static Voxel of(Role role, Form form) {
        return of(role, form, Direction.UP);
    }

    public static Voxel of(Role role, Form form, Direction facing) {
        return SHARED[pack(role, form, facing)];
    }

    /** This voxel as a number from 1 to 4095; 0 is never used, so it can mean "nothing". */
    public int pack() {
        return pack(role, form, facing);
    }

    /** The voxel of {@link #pack()}; {@link #KEEP} for 0. */
    public static Voxel unpack(int packed) {
        return packed == 0 ? KEEP : SHARED[packed];
    }

    public Voxel with(Direction facing) {
        return of(role, form, facing);
    }

    public Voxel with(Form form) {
        return of(role, form, facing);
    }

    /** Whether the block is a full cube that holds things up and seals: the full form of a solid role. */
    public boolean isFullSolid() {
        return form == Form.FULL && role.solid();
    }

    private static int pack(Role role, Form form, Direction facing) {
        return (role.ordinal() + 1) | form.ordinal() << 5 | facing.ordinal() << 9;
    }
}
