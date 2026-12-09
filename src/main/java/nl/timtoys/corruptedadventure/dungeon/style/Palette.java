package nl.timtoys.corruptedadventure.dungeon.style;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * Role to material for one side of a dungeon. A role without its own material borrows one (a trim from the wall, a
 * floor accent from the floor; see {@link #borrowed}); air, openings, water, hidden light and grilles have defaults.
 */
public record Palette(EnumMap<Role, Weighted> roles) {
    private static final BlockState HIDDEN_LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11);

    public Palette {
        roles = new EnumMap<>(roles);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** The block of a voxel, or null for {@link Role#KEEP}; connections and stair corners are added by the writer. */
    @Nullable
    public BlockState state(Voxel v, float weather, RandomSource r) {
        Role role = v.role();
        Weighted own = roles.get(role);
        switch (role) {
            case KEEP:
                return null;
            case AIR, PORT:
                return Blocks.AIR.defaultBlockState();
            case LIGHT:
                return own == null ? HIDDEN_LIGHT : own.pick(weather, r).light(v.facing());
            case LIGHT_HIDDEN:
                return own == null ? HIDDEN_LIGHT : own.pick(weather, r).state(v.form(), v.facing());
            case FLUID:
                return own == null ? Blocks.WATER.defaultBlockState() : own.pick(weather, r).state(Form.FULL, v.facing());
            case MECHANISM:
                if (own == null) {
                    return Blocks.IRON_BARS.defaultBlockState();
                }
                break;
            default:
                break;
        }
        Weighted weighted = own;
        for (Role at = role; weighted == null && at != null; at = borrowed(at)) {
            weighted = roles.get(at);
        }
        return weighted == null ? Blocks.STONE_BRICKS.defaultBlockState() : weighted.pick(weather, r).state(v.form(), v.facing());
    }

    /** The role whose material a role without its own takes, or null. */
    @Nullable
    static Role borrowed(Role role) {
        return switch (role) {
            case WALL_TRIM, PILLAR, CEILING, RUBBLE, RAIL, STRATA, SHELL -> Role.WALL;
            case ARCH -> Role.WALL_TRIM;
            case FLOOR_ACCENT, STAIR, SEDIMENT -> Role.FLOOR;
            case FLOOR -> Role.WALL;
            case CORRUPTION, GROWTH -> Role.RUBBLE;
            default -> null;
        };
    }

    public static final class Builder {
        private final Map<Role, Weighted> roles = new EnumMap<>(Role.class);

        public Builder put(Role role, Weighted weighted) {
            roles.put(role, weighted);
            return this;
        }

        public Builder put(Role role, Family family) {
            return put(role, Weighted.of(family));
        }

        public Palette build() {
            return new Palette(new EnumMap<>(roles));
        }
    }
}
