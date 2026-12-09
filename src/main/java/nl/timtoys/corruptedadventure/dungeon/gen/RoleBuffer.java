package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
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

    /** Puts {@code v} unless what is there has a higher priority; nothing outside the area. */
    public void put(int x, int y, int z, Voxel v, int priority) {
        if (!area.isInside(x, y, z)) {
            return;
        }
        int i = index(x, y, z);
        int p = Math.max(0, Math.min(MAX_PRIORITY, priority)) + 1;
        if (p >= priorities[i]) {
            voxels[i] = (short) v.pack();
            priorities[i] = (byte) p;
        }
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
