package nl.timtoys.corruptedadventure.dungeon.plan;

/** The natural terrain round a site, before anything was built: a local column to a local y. Thread-safe. */
public interface TerrainProbe {
    /** The first free local y above ground or water. */
    int surface(int x, int z);

    /** The first free local y above the ground, under water too. */
    int floor(int x, int z);
}
