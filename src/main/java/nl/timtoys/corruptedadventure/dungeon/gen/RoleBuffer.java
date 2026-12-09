package nl.timtoys.corruptedadventure.dungeon.gen;

import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * The roles of one chunk of a dungeon and a margin round it, before they become blocks: what every element puts there,
 * the highest priority winning per voxel.
 * <p>
 * Contract stub (D1·0): only the interfaces; the buffer itself comes with the engine core (D1).
 */
public final class RoleBuffer {
    private RoleBuffer() {
    }

    /** Reads roles in a plan's local coordinates; {@link Voxel#KEEP} where nothing was put. */
    public interface View {
        Voxel get(int x, int y, int z);
    }

    /** Where modules put their roles: a voxel replaces the one there when its priority is at least as high. */
    public interface Sink extends View {
        void put(int x, int y, int z, Voxel v, int priority);
    }
}
