package nl.timtoys.corruptedadventure.dungeon.field;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Comparator;
import java.util.List;

/**
 * The rock of the deep by world height: bands of stone, their borders ragged by a few blocks. What the shell is made
 * of where it fills a cave or a pocket of water, so the patch looks like the rock round it.
 */
public record Strata(List<Band> bands) {
    private static final int RAGGED = 2;

    /** Rock below {@code top} (world y, exclusive) down to the next band. */
    public record Band(int top, BlockState rock) {
    }

    public Strata {
        bands = bands.stream().sorted(Comparator.comparingInt(Band::top)).toList();
        if (bands.isEmpty()) {
            throw new IllegalArgumentException("Strata need at least one band");
        }
    }

    /** Stone above the world's zero, deepslate below. */
    public static Strata standard() {
        return new Strata(List.of(new Band(0, Blocks.DEEPSLATE.defaultBlockState()),
                new Band(Integer.MAX_VALUE, Blocks.STONE.defaultBlockState())));
    }

    public BlockState rock(DungeonNoise noise, int x, int y, int z) {
        int ragged = y + Math.round(noise.hash(x, y, z) * (2 * RAGGED)) - RAGGED;
        for (Band band : bands) {
            if (ragged < band.top()) {
                return band.rock();
            }
        }
        return bands.get(bands.size() - 1).rock();
    }
}
