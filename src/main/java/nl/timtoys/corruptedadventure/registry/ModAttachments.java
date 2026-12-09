package nl.timtoys.corruptedadventure.registry;

import com.mojang.serialization.Codec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.condition.ConditionMeters;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonCheckpoint;
import nl.timtoys.corruptedadventure.entity.nightmare.director.NightmareThreat;

/** Data attachments (per player and other holders). */
public final class ModAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, CorruptedAdventure.MOD_ID);

    /**
     * Condition meters of a player. Saved with the player (kept on logout and dimension change); not copied on death,
     * so a respawned player starts at 0.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ConditionMeters>> CONDITION_METERS =
            ATTACHMENT_TYPES.register("condition_meters",
                    () -> AttachmentType.builder(ConditionMeters::new).serialize(ConditionMeters.CODEC).build());

    /**
     * Phase 4: the Nightmare threat per ring of a player. Saved with the player and kept on death: dying does not make a
     * Nightmare forget you.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<NightmareThreat>> NIGHTMARE_THREAT =
            ATTACHMENT_TYPES.register("nightmare_threat",
                    () -> AttachmentType.builder(NightmareThreat::new).serialize(NightmareThreat.CODEC).copyOnDeath().build());

    /** Phase 4: the seals a player has broken (bits, see {@code SealProgress}); kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> BROKEN_SEALS =
            ATTACHMENT_TYPES.register("broken_seals",
                    () -> AttachmentType.builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    // dungeons (D4): the seal hearth a player last lit. Kept on death, so dying again in the dungeon brings them back
    // to it too; the runtime forgets it when they leave or win (Hearths).
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DungeonCheckpoint>> DUNGEON_CHECKPOINT =
            ATTACHMENT_TYPES.register("dungeon_checkpoint", () -> AttachmentType.builder(() -> DungeonCheckpoint.NONE)
                    .serialize(DungeonCheckpoint.CODEC).copyOnDeath().build());

    private ModAttachments() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENT_TYPES.register(modBus);
    }
}
