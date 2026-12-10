package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.core.Direction;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * The step of one column of a flight, from walking levels (the feet of the column and of its neighbours along the
 * flight). Vanilla's rule: a stair block bridges its own layer's top and the half below, so the stair belongs in the
 * column that is <em>higher than the one you come from</em>, and the top stair lies in the layer of the upper floor. Put
 * it one column early (where the next one is higher) and the flight ends in a full block to climb.
 */
public final class Treads {
    private Treads() {
    }

    /**
     * The block under {@code feet} (at {@code feet - 1}): a stair facing {@code up} when this column is higher than the
     * one before it, a stair facing back when it is higher than the one after it, else {@code flat}.
     *
     * @param before the walking level of the column before (the lower end's side, against {@code up})
     * @param after  the walking level of the column after (towards {@code up})
     */
    public static Voxel at(int before, int feet, int after, Direction up, Voxel flat) {
        if (feet > before) {
            return Voxel.of(Role.STAIR, Form.STAIR, up);
        }
        if (feet > after) {
            return Voxel.of(Role.STAIR, Form.STAIR, up.getOpposite());
        }
        return flat;
    }
}
