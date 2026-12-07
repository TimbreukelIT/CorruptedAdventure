package nl.timtoys.corruptedadventure.client.warden;

import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.network.WardenArenaPayload;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * The arena states the server sent, for a warden's fog and effects. A state not repeated for two seconds is forgotten.
 * The temple's measures come from the kind ({@code kind.temple().layout()}) and the {@link State#site()}.
 */
public final class ClientWardenArenas {
    private static final long FORGET_TICKS = 40;

    /** @param received client game time it arrived */
    public record State(WardenKind kind, WardenSite site, WardenArena.Status status, int phase, int filled, float[] values,
                        long received) {
    }

    private static final Map<String, State> STATES = new HashMap<>();

    private ClientWardenArenas() {
    }

    public static void handle(WardenArenaPayload payload, IPayloadContext context) {
        STATES.put(payload.arena(), new State(payload.kind(), new WardenSite(payload.origin(), payload.facing()),
                WardenArena.Status.values()[payload.status()], payload.phase(), payload.filled(), payload.values(),
                context.player().level().getGameTime()));
    }

    /** The freshest state of a kind near the player, or null. */
    @Nullable
    public static State of(WardenKind kind) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return null;
        }
        long now = minecraft.level.getGameTime();
        State best = null;
        for (State state : STATES.values()) {
            if (state.kind() == kind && Math.abs(now - state.received()) <= FORGET_TICKS
                    && (best == null || state.received() > best.received())) {
                best = state;
            }
        }
        return best;
    }

    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        STATES.clear();
    }
}
