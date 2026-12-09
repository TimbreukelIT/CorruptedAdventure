package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.Direction;

/** The column of a temple's middle and the way its front (local +Z) faces. */
public record SiteSpot(int x, int z, Direction facing) {
}
