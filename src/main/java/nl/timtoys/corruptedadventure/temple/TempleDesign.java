package nl.timtoys.corruptedadventure.temple;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.dungeon.plan.Port;

import java.util.Map;

/**
 * What one seal warden stream delivers for its temple: where it stands, its shape in local coordinates and the
 * generator that writes it, terrain and all. One shared instance per kind, used by worldgen threads, so it holds no
 * state. Local coordinates: (0, 0, 0) is the middle of the arena where entities stand (the floor block is y = -1) and
 * +Z points out of the front, the main gate ({@link WardenSite#facing()}).
 */
public interface TempleDesign {
    /** The measures the arena and the protection work with; constant. */
    TempleLayout layout();

    /**
     * Writes the temple and its own terrain. Called once per chunk it touches with the canvas clipped to that chunk, in
     * any order, so it must be a pure function of the position (and {@link TempleCanvas#random}): never of what an
     * earlier call did. Loop with {@link TempleCanvas#columns}. It can only reach {@link TempleLayout#bounds()}.
     */
    void build(TempleCanvas canvas);

    /**
     * The one place of this temple in a world, a pure function of the seed. Default: a seeded point on the noisy
     * boundary line, the front towards the world's centre. Called from worldgen threads.
     */
    default SiteSpot locate(SpotContext context) {
        return context.defaultSpot();
    }

    /** The y of local 0; default the natural surface at the spot. Pure: worldgen and the arena must agree. */
    default int originY(HeightContext context) {
        return context.surface(context.spot().x(), context.spot().z());
    }

    /**
     * Local box (only x and z count) in which, and just round which, no trees grow at worldgen, so none is left cut in
     * half by the temple. Default: the whole bounds. Thread-safe and constant.
     */
    default BoundingBox treeClearance() {
        return layout().bounds();
    }

    /** Whether a local position is inside the arena (who fights, who is thrown out). Default: the arena box. */
    default boolean inArena(Vec3 local) {
        return layout().arenaContains(local);
    }

    /**
     * The openings where a dungeon joins this temple, by name ({@code "entry"}, {@code "arena"}, {@code "exit"}), in
     * local coordinates. Default none: a temple without a dungeon does not change.
     */
    default Map<String, Port> ports() {
        return Map.of();
    }
}
