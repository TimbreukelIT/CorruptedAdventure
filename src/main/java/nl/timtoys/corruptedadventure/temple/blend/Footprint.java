package nl.timtoys.corruptedadventure.temple.blend;

/** The ground plan of what a temple builds itself, in local coordinates: how far a column lies outside it. */
@FunctionalInterface
public interface Footprint {
    /** Distance in blocks to the footprint; 0 or less inside. Pure. */
    double distance(int x, int z);

    static Footprint circle(int centreX, int centreZ, double radius) {
        return (x, z) -> Math.hypot(x - centreX, z - centreZ) - radius;
    }

    /** An inclusive box; the distance rounds its corners. */
    static Footprint box(int minX, int minZ, int maxX, int maxZ) {
        return (x, z) -> Math.hypot(Math.max(0, Math.max(minX - x, x - maxX)), Math.max(0, Math.max(minZ - z, z - maxZ)));
    }

    default Footprint or(Footprint other) {
        return (x, z) -> Math.min(distance(x, z), other.distance(x, z));
    }
}
