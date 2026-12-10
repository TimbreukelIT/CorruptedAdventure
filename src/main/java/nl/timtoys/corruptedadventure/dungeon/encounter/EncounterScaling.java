package nl.timtoys.corruptedadventure.dungeon.encounter;

import nl.timtoys.corruptedadventure.config.ServerConfig;

/**
 * How encounters grow with the players (decision 30, {@code 08-pacing-encounters-coop.md} §3.6): generic rosters bring a
 * share more mobs and health per extra player, and a dungeon never has more than a few mobs fighting at once nor an
 * encounter more than {@code maxPerRun} in one run. The numbers live in {@code [dungeons.encounters]}.
 */
public final class EncounterScaling {
    private EncounterScaling() {
    }

    /** A wave of a generic roster: one mob per spawn point, plus {@code perExtra} of that per extra player (rounded up). */
    public static int genericSize(int points, int players, double perExtra) {
        double size = points * (1.0 + perExtra * Math.max(0, players - 1));
        return Math.max(points, (int) Math.ceil(size - 1.0E-9));
    }

    public static int genericSize(int points, int players) {
        return genericSize(points, players, ServerConfig.DUNGEON_ENCOUNTERS.mobsPerExtraPlayer.get());
    }

    /** The health multiplier for {@code players}: 1 solo, + {@code perExtra} per extra player. */
    public static double healthFactor(int players, double perExtra) {
        return 1.0 + perExtra * Math.max(0, players - 1);
    }

    public static double healthFactor(int players) {
        return healthFactor(players, ServerConfig.DUNGEON_ENCOUNTERS.healthPerExtraPlayer.get());
    }

    /** At most this many mobs at once in one dungeon. */
    public static int aliveCap(int players, int solo, int perExtra, int limit) {
        return Math.max(1, Math.min(limit, solo + perExtra * Math.max(0, players - 1)));
    }

    static int aliveCap(int players) {
        return aliveCap(players, ServerConfig.DUNGEON_ENCOUNTERS.maxAliveSolo.get(),
                ServerConfig.DUNGEON_ENCOUNTERS.maxAlivePerExtraPlayer.get(), ServerConfig.DUNGEON_ENCOUNTERS.maxAliveLimit.get());
    }

    /**
     * How many stand up in the next burst of a wave of {@code size}: what the wave still owes, within the run's cap and
     * the room the dungeon has left; 0 = none now.
     */
    public static int burst(int size, int waveSpawned, int runSpawned, int maxPerRun, int room) {
        return Math.max(0, Math.min(Math.min(size - waveSpawned, maxPerRun - runSpawned), room));
    }
}
