package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EncounterRunTest {
    @Test
    void aRunSurvivesARoundTripThroughNbt() {
        EncounterRun run = new EncounterRun();
        run.status = EncounterRun.Status.ACTIVE;
        run.wave = 1;
        run.waveSpawned = 2;
        run.spawned = 5;
        run.peak = 3;
        run.delay = 17;
        UUID awake = new UUID(1L, 2L);
        UUID statue = new UUID(3L, 4L);
        UUID called = new UUID(5L, 6L);
        run.alive.add(awake);
        run.alive.add(statue);
        run.alive.add(called);
        run.dormant.add(statue);
        run.summoned.add(called);
        run.lastSeen.put(awake, new BlockPos(10, -20, 30));
        run.home.put(awake, new BlockPos(11, -20, 31));
        run.home.put(statue, new BlockPos(-5, 64, 7));
        // Not saved: an omen restarts after loading.
        run.omen = 7;
        run.omenAt.add(BlockPos.ZERO);

        CompoundTag tag = run.save();
        EncounterRun copy = EncounterRun.load(tag);

        assertEquals(EncounterRun.Status.ACTIVE, copy.status);
        assertEquals(1, copy.wave);
        assertEquals(2, copy.waveSpawned);
        assertEquals(5, copy.spawned);
        assertEquals(3, copy.peak);
        assertEquals(17, copy.delay);
        assertEquals(List.of(awake, statue, called), List.copyOf(copy.alive));
        assertEquals(List.of(statue), List.copyOf(copy.dormant));
        assertEquals(List.of(called), List.copyOf(copy.summoned));
        assertEquals(new BlockPos(10, -20, 30), copy.lastSeen.get(awake));
        assertEquals(new BlockPos(11, -20, 31), copy.home.get(awake));
        assertEquals(new BlockPos(-5, 64, 7), copy.home.get(statue));
        assertEquals(-1, copy.omen);
        assertTrue(copy.omenAt.isEmpty());
        assertEquals(tag, copy.save(), "saving again gives the same tag");
    }

    @Test
    void anUnknownStatusLoadsIdleAndClearForgetsEverything() {
        CompoundTag tag = new CompoundTag();
        tag.putString("status", "SOMETHING_NEW");
        assertEquals(EncounterRun.Status.IDLE, EncounterRun.load(tag).status);

        EncounterRun run = new EncounterRun();
        run.status = EncounterRun.Status.CLEARED;
        run.spawned = 9;
        UUID called = UUID.randomUUID();
        run.alive.add(called);
        run.summoned.add(called);
        run.clear();
        assertEquals(EncounterRun.Status.IDLE, run.status);
        assertEquals(0, run.spawned);
        assertTrue(run.alive.isEmpty());
        assertTrue(run.summoned.isEmpty());
    }
}
