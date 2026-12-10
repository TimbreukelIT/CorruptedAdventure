package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * The roles of one chunk of a dungeon and a margin round it, before they become blocks: what every element puts there,
 * the highest priority winning per voxel. Plan-local coordinates; the {@code core} is the chunk, the margin of
 * {@value #MARGIN} lets the shell (at most 3 thick) and the connections (1) see the neighbours across the chunk edge
 * exactly as the neighbouring chunk does. Packed: a short per voxel (0 = nothing put) and a byte of priority.
 */
public final class RoleBuffer {
    public static final int MARGIN = 4;
    /** Priorities are kept from 0 to this; more counts as this. */
    public static final int MAX_PRIORITY = 126;

    /** Reads roles in a plan's local coordinates; {@link Voxel#KEEP} where nothing was put. */
    public interface View {
        Voxel get(int x, int y, int z);
    }

    /** Where modules put their roles: a voxel replaces the one there when its priority is at least as high. */
    public interface Sink extends View {
        void put(int x, int y, int z, Voxel v, int priority);
    }

    private final BoundingBox core;
    private final BoundingBox area;
    private final int sizeX;
    private final int sizeZ;
    private final short[] voxels;
    private final byte[] priorities;
    private final byte[] links;
    private final Sink sink = new Sink() {
        @Override
        public void put(int x, int y, int z, Voxel v, int priority) {
            RoleBuffer.this.put(x, y, z, v, priority);
        }

        @Override
        public Voxel get(int x, int y, int z) {
            return RoleBuffer.this.get(x, y, z);
        }
    };

    /** A buffer for {@code core} (a chunk in local coordinates, with the y range to hold) and its margin sideways. */
    public RoleBuffer(BoundingBox core) {
        this(core, MARGIN);
    }

    public RoleBuffer(BoundingBox core, int margin) {
        this.core = core;
        this.area = new BoundingBox(core.minX() - margin, core.minY(), core.minZ() - margin,
                core.maxX() + margin, core.maxY(), core.maxZ() + margin);
        this.sizeX = area.getXSpan();
        this.sizeZ = area.getZSpan();
        int size = sizeX * sizeZ * area.getYSpan();
        this.voxels = new short[size];
        this.priorities = new byte[size];
        this.links = new byte[size];
    }

    /** The chunk: what gets written. */
    public BoundingBox core() {
        return core;
    }

    /** The chunk and its margin: what is kept. */
    public BoundingBox area() {
        return area;
    }

    /** This buffer as the modules see it. */
    public Sink sink() {
        return sink;
    }

    /**
     * Puts {@code v} unless what is there has a higher priority; nothing outside the area. A tread ({@link #isTread})
     * is the exception both ways: it never gives way to air or a plain floor, and takes their place whatever their
     * priority, so a doorway, a room's rock or a landing that reaches over a flight never cuts its steps away (a wall
     * still does, by priority).
     */
    public void put(int x, int y, int z, Voxel v, int priority) {
        if (!area.isInside(x, y, z)) {
            return;
        }
        int i = index(x, y, z);
        int p = Math.max(0, Math.min(MAX_PRIORITY, priority)) + 1;
        if (replaces(Voxel.unpack(voxels[i]), priorities[i], v, p)) {
            voxels[i] = (short) v.pack();
            priorities[i] = (byte) Math.max(p, priorities[i]);
        }
    }

    /** Whether {@code v} put at {@code priority} takes the place of {@code old} put at {@code oldPriority}: {@link #put}'s rule. */
    public static boolean replaces(Voxel old, int oldPriority, Voxel v, int priority) {
        if (isTread(old) && givesWay(v)) {
            return false;
        }
        if (isTread(v) && givesWay(old)) {
            return true;
        }
        return priority >= oldPriority;
    }

    /** A step to walk on: a {@link Role#STAIR} stair or slab, not the masonry under a flight. */
    public static boolean isTread(Voxel v) {
        return v.role() == Role.STAIR && (v.form() == Form.STAIR && v.facing().getAxis().isHorizontal()
                || v.form() == Form.SLAB);
    }

    /** What a tread takes the place of: air, an opening, or a plain floor block (a threshold, a landing). */
    private static boolean givesWay(Voxel v) {
        return switch (v.role()) {
            case AIR, PORT -> true;
            case FLOOR, FLOOR_ACCENT -> v.form() == Form.FULL;
            default -> false;
        };
    }

    public Voxel get(int x, int y, int z) {
        if (!area.isInside(x, y, z)) {
            return Voxel.KEEP;
        }
        return Voxel.unpack(voxels[index(x, y, z)]);
    }

    /** Whether any element put something there (an explicit {@link Role#KEEP} too). */
    public boolean isSet(int x, int y, int z) {
        return area.isInside(x, y, z) && voxels[index(x, y, z)] != 0;
    }

    /** The priority of what is there, or -1 for nothing. */
    public int priority(int x, int y, int z) {
        return area.isInside(x, y, z) ? priorities[index(x, y, z)] - 1 : -1;
    }

    /** Replaces the voxel there without looking at priorities (for the passes); nothing outside the area. */
    public void replace(int x, int y, int z, Voxel v) {
        if (area.isInside(x, y, z)) {
            int i = index(x, y, z);
            voxels[i] = (short) v.pack();
            if (priorities[i] == 0) {
                priorities[i] = 1;
            }
        }
    }

    /** The connection bits the connect pass worked out ({@link ConnectPass}); 0 outside. */
    public int links(int x, int y, int z) {
        return area.isInside(x, y, z) ? links[index(x, y, z)] & 0xFF : 0;
    }

    void setLinks(int x, int y, int z, int bits) {
        if (area.isInside(x, y, z)) {
            links[index(x, y, z)] = (byte) bits;
        }
    }

    private int index(int x, int y, int z) {
        return ((y - area.minY()) * sizeZ + (z - area.minZ())) * sizeX + (x - area.minX());
    }
}
