package nl.timtoys.corruptedadventure.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.HashMap;
import java.util.Map;

/**
 * Server → players near a dungeon: the values of its state the client renders with (the runtime, D4, sends only what
 * changed). Contract (D1·0): not registered until D4 does.
 */
public record DungeonStatePayload(WardenKind kind, Map<String, Float> values) implements CustomPacketPayload {
    public static final Type<DungeonStatePayload> TYPE = new Type<>(CorruptedAdventure.id("dungeon_state"));

    public static final StreamCodec<ByteBuf, DungeonStatePayload> STREAM_CODEC = StreamCodec.composite(
            DungeonRegionsPayload.KIND, DungeonStatePayload::kind,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.FLOAT), DungeonStatePayload::values,
            DungeonStatePayload::new);

    public DungeonStatePayload {
        values = Map.copyOf(values);
    }

    @Override
    public Type<DungeonStatePayload> type() {
        return TYPE;
    }
}
