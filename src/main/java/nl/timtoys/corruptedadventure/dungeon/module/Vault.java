package nl.timtoys.corruptedadventure.dungeon.module;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;

/**
 * A hall under a round barrel vault with ribs over the pilasters. Frame as {@link Hall}; the side walls stand up to
 * {@code springing} (the y of the cornice), the vault rises half the inner width above it.
 */
public record Vault(Transform at, int width, int length, int springing, int bay) implements Module {
    public Vault {
        if (width % 2 == 0 || width < 2 * Rooms.WALL + 3 || length < 2 * Rooms.WALL + 3 || springing < 2) {
            throw new IllegalArgumentException("Vault too small or even: " + width + "x" + length + " from " + springing);
        }
    }

    /** The highest y of air, under the crown. */
    public int crown() {
        return intrados(0);
    }

    public int height() {
        return crown() + 2;
    }

    public BoundingBox frame() {
        return new BoundingBox(-width / 2, 0, 0, width / 2, height() - 1, length - 1);
    }

    @Override
    public BoundingBox bounds() {
        return at.apply(frame());
    }

    @Override
    public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        Rooms.emit(new FrameSink(sink, at, ctx), width / 2, length, height() - 1, this::intrados, springing, bay);
    }

    private int intrados(int x) {
        double radius = width / 2 - Rooms.WALL + 0.5;
        return springing + (int) Math.floor(Math.sqrt(Math.max(0.0, radius * radius - x * x)));
    }
}
