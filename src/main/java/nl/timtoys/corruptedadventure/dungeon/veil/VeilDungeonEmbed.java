package nl.timtoys.corruptedadventure.dungeon.veil;

import com.mojang.logging.LogUtils;
import nl.timtoys.corruptedadventure.dungeon.gen.ChunkIndex;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.Embedder;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.veil.VeilGully;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * The part of De Onderkerk that follows the land: everything under and in the cloister has fixed measures, only the
 * culvert's open steps end where they meet the gully's bed, and the way out climbs the -x bank as high as the land of
 * ring 2 stands there. Pure: the same terrain gives the same stairs.
 */
final class VeilDungeonEmbed {
    private static final Logger LOGGER = LogUtils.getLogger();

    private VeilDungeonEmbed() {
    }

    /**
     * The culvert with its open steps up to the gully's bed as the temple lays it: no higher than the land
     * ({@link #bed}). From the portal one step up per block until a step's top reaches the bed beyond it: on land as
     * high as the gully that is one past {@link VeilDungeonLayout#MOUTH_Z}, where the bed's own next riser stands (a
     * full block, taken by the last step); on lower land sooner, down to a single step out of a bed level with the
     * forecourt. The portal, the tunnel and the landing never move.
     */
    static Culvert culvert(TerrainProbe terrain) {
        int portalZ = VeilDungeonLayout.MOUTH_Z - VeilDungeonLayout.CULVERT_OPEN;
        int lastZ = VeilDungeonLayout.MOUTH_Z - VeilDungeonLayout.CULVERT_STEPS + 1;
        // The block of the step at the portal; a step's top is the walking level of the next one's block.
        int portalStep = VeilDungeonLayout.mouthFeet() - 1 - VeilDungeonLayout.CULVERT_OPEN;
        int top = portalZ + 1;
        while (top <= VeilDungeonLayout.MOUTH_Z && portalStep + (top - portalZ) + 1 < bed(terrain, top + 1)) {
            top++;
        }
        int block = portalStep + (top - portalZ);
        int kerb = Math.min(block, bed(terrain, top - 1) - 1);
        return new Culvert(VeilDungeonLayout.MOUTH_X, top, block, kerb, top - portalZ, top - lastZ + 1,
                VeilDungeonLayout.LANDING);
    }

    /**
     * The walking level of the gully's bed across the culvert's steps at {@code z}, its lowest column: as
     * {@code VeilCloisterDesign} lays it, the gully's own height or the land where that lies lower, never under the
     * forecourt's level. From the generator's land, so a block or two off where the land is rough.
     */
    static int bed(TerrainProbe terrain, int z) {
        int low = VeilGully.height(z);
        for (int x = VeilDungeonLayout.MOUTH_X - Culvert.HALF; x <= VeilDungeonLayout.MOUTH_X + Culvert.HALF; x++) {
            low = Math.min(low, Math.max(0, terrain.floor(x, z)));
        }
        return low;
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

    /**
     * The arch on its ridge west of the bank stair: the first of up to 16 spots (further west, then a little to either
     * side) where the land under its crest is level within 3, dry and about as high as the stair's top, so the way
     * goes on over the land; none (a cliff, a lake): right behind the stair's top, at the foot of what rises there.
     */
    static ViewArch viewArch(TerrainProbe terrain, BankStair bank, long seed) {
        int end = bank.x(bank.length() - 1);
        int reach = ViewArch.CREST_HALF_X + ViewArch.RAMP;
        int near = Math.max(end - reach - VeilDungeonLayout.ARCH_GAP, FURTHEST + reach + 1);
        ViewArch fallback = new ViewArch(near, bank.z(), bank.top());
        ViewArch arch = Embedder.firstFit(seed, ARCH_TRIES,
                i -> at(terrain, near - 2 * (i / 3), ARCH_SIDE[i % 3]),
                candidate -> fits(terrain, candidate, bank.top()),
                () -> fallback);
        if (LOGGER.isDebugEnabled()) {
            // D8's embed sweep: how often the arch falls back (asking fits again would miss it against a cliff, which
            // fits only rejects below the crest) and how high its ridge stands over the land.
            LOGGER.debug("veil arch at local {} {} base {}: ridge {} over the lowest land under its crest{}", arch.x(),
                    arch.z(), arch.base(), arch.base() - lowest(terrain, arch), arch == fallback ? ", fallback" : "");
        }
        return arch;
    }

    private static int lowest(TerrainProbe terrain, ViewArch arch) {
        int low = Integer.MAX_VALUE;
        for (int px = arch.x() - ViewArch.CREST_HALF_X; px <= arch.x() + ViewArch.CREST_HALF_X; px++) {
            for (int pz = arch.z() - ViewArch.CREST_HALF_Z; pz <= arch.z() + ViewArch.CREST_HALF_Z; pz++) {
                low = Math.min(low, terrain.surface(px, pz));
            }
        }
        return low;
    }

    private static final int ARCH_TRIES = 16;
    /** The furthest west the arch's far foot may lie: its land skirt and the chunk margin still within reach. */
    private static final int FURTHEST = -TempleLayout.MAX_REACH + ChunkIndex.BLEND_REACH + RoleBuffer.MARGIN;
    private static final int[] ARCH_SIDE = {0, -4, 4};

    private static ViewArch at(TerrainProbe terrain, int x, int z) {
        int high = Integer.MIN_VALUE;
        for (int px = x - ViewArch.CREST_HALF_X; px <= x + ViewArch.CREST_HALF_X; px++) {
            for (int pz = z - ViewArch.CREST_HALF_Z; pz <= z + ViewArch.CREST_HALF_Z; pz += 2) {
                high = Math.max(high, terrain.surface(px, pz));
            }
        }
        return new ViewArch(x, z, high);
    }

    private static boolean fits(TerrainProbe terrain, ViewArch arch, int stairTop) {
        // Its land skirt too within the dungeon's reach.
        if (Math.abs(arch.base() - stairTop) > 3 || arch.westFoot() < FURTHEST) {
            return false;
        }
        for (int px = arch.x() - ViewArch.CREST_HALF_X; px <= arch.x() + ViewArch.CREST_HALF_X; px += 2) {
            for (int pz = arch.z() - ViewArch.CREST_HALF_Z; pz <= arch.z() + ViewArch.CREST_HALF_Z; pz += 2) {
                int surface = terrain.surface(px, pz);
                if (arch.base() - surface > 3 || terrain.floor(px, pz) < surface) {
                    return false;
                }
            }
        }
        return true;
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
