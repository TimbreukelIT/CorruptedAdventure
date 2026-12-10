package nl.timtoys.corruptedadventure.dungeon.veil;

import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of De Onderkerk that follows the land: everything under and in the cloister has fixed measures, only the way
 * out climbs the -x bank as high as the land of ring 2 stands there. Pure: the same terrain gives the same stair.
 */
final class VeilDungeonEmbed {
    private VeilDungeonEmbed() {
    }

    /**
     * The bank stair from the Veil Gate west: two up in every three columns until it stands on the land, then three
     * level columns on top; at least {@link VeilDungeonLayout#BANK_STAIR_MIN} columns, at most
     * {@link VeilDungeonLayout#BANK_STAIR_MAX} (a cliff beyond that is met by its foot).
     */
    static BankStair bankStair(TerrainProbe terrain) {
        List<Integer> feet = new ArrayList<>();
        List<Integer> ground = new ArrayList<>();
        int x = VeilDungeonLayout.BANK_STAIR_X;
        int climbed = -1;
        for (int i = 0; i < VeilDungeonLayout.BANK_STAIR_MAX; i++) {
            int f = climbed >= 0 ? feet.get(climbed) : 2 * i / 3;
            int g = land(terrain, x - i);
            feet.add(f);
            ground.add(g);
            if (climbed < 0 && i + 1 >= VeilDungeonLayout.BANK_STAIR_MIN && f >= g) {
                climbed = i;
            }
            if (climbed >= 0 && i >= climbed + 3) {
                break;
            }
        }
        return new BankStair(x, 0, feet.stream().mapToInt(Integer::intValue).toArray(),
                ground.stream().mapToInt(Integer::intValue).toArray());
    }

    /** The highest first free layer across the stair's width at column {@code x}. */
    private static int land(TerrainProbe terrain, int x) {
        int high = Integer.MIN_VALUE;
        for (int z = -BankStair.HALF - BankStair.WALL; z <= BankStair.HALF + BankStair.WALL; z++) {
            high = Math.max(high, terrain.surface(x, z));
        }
        return high;
    }
}
