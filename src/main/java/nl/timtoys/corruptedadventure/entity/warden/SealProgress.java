package nl.timtoys.corruptedadventure.entity.warden;

import net.minecraft.world.entity.player.Player;
import nl.timtoys.corruptedadventure.registry.ModAttachments;

/**
 * Which seals a player has broken (an attachment, kept on death). The boundary system of phase 5 reads this.
 */
public final class SealProgress {
    private SealProgress() {
    }

    public static boolean isBroken(Player player, WardenKind kind) {
        return (player.getData(ModAttachments.BROKEN_SEALS) & bit(kind)) != 0;
    }

    public static void set(Player player, WardenKind kind, boolean broken) {
        int seals = player.getData(ModAttachments.BROKEN_SEALS);
        player.setData(ModAttachments.BROKEN_SEALS, broken ? seals | bit(kind) : seals & ~bit(kind));
    }

    private static int bit(WardenKind kind) {
        return 1 << (kind.seal() - 1);
    }
}
