package nl.timtoys.corruptedadventure.dungeon.style;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * The materials of one role with their weights, fresh and worn: the more weathered a spot, the likelier a worn one.
 */
public record Weighted(List<Entry> entries) {
    public record Entry(Family family, int weight, boolean worn) {
    }

    public Weighted {
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("A role needs at least one material");
        }
        entries = List.copyOf(entries);
    }

    public static Weighted of(Family family) {
        return new Weighted(List.of(new Entry(family, 1, false)));
    }

    public static Builder builder() {
        return new Builder();
    }

    /** @param weather 0 (fresh) to 1 (worn): the chance a worn material is taken, when there is one */
    public Family pick(float weather, RandomSource random) {
        boolean worn = random.nextFloat() < weather;
        int total = 0;
        for (Entry entry : entries) {
            if (entry.worn == worn) {
                total += entry.weight;
            }
        }
        if (total == 0) {
            worn = !worn;
            for (Entry entry : entries) {
                total += entry.worn == worn ? entry.weight : 0;
            }
        }
        int roll = random.nextInt(total);
        for (Entry entry : entries) {
            if (entry.worn == worn) {
                roll -= entry.weight;
                if (roll < 0) {
                    return entry.family;
                }
            }
        }
        return entries.get(0).family;
    }

    public static final class Builder {
        private final List<Entry> entries = new ArrayList<>();

        public Builder fresh(Family family, int weight) {
            entries.add(new Entry(family, weight, false));
            return this;
        }

        public Builder worn(Family family, int weight) {
            entries.add(new Entry(family, weight, true));
            return this;
        }

        public Weighted build() {
            return new Weighted(entries);
        }
    }
}
