package nl.timtoys.corruptedadventure.dungeon.protect;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;

/**
 * Decision 15 for the dungeons: their {@code protect} boxes (rock shell included) as a chunk index, consulted by
 * {@code TempleProtection.isProtected} and through it by the fluid and dispenser mixins. Only the dungeons the runtime
 * knows (generated with this world) count; the runtime's own block changes go round it. Server thread.
 */
public final class DungeonProtection {
    private record State(@Nullable ServerLevel level, ProtectionIndex index) {
    }

    private static volatile State state = new State(null, ProtectionIndex.EMPTY);

    private DungeonProtection() {
    }

    /** The protected world boxes of every known dungeon of {@code level} (by dungeon id), replacing the old ones. */
    public static void update(ServerLevel level, Map<String, List<BoundingBox>> boxes) {
        state = new State(level, new ProtectionIndex(boxes));
    }

    /** Forgets everything (server stopped). */
    public static void clear() {
        state = new State(null, ProtectionIndex.EMPTY);
    }

    /** Cheap outside every dungeon: a few comparisons, no allocation. */
    public static boolean protects(ServerLevel level, BlockPos pos) {
        return owner(level, pos) != null;
    }

    /** The id of the dungeon protecting {@code pos}, or null. */
    @Nullable
    public static String owner(ServerLevel level, BlockPos pos) {
        State current = state;
        if (current.level() != level) {
            return null;
        }
        String owner = current.index().owner(pos.getX(), pos.getY(), pos.getZ());
        return owner != null && ServerConfig.SPEC.isLoaded() && ServerConfig.DUNGEONS.protectDungeons.get() ? owner : null;
    }
}
