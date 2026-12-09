package nl.timtoys.corruptedadventure.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.VarInt;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;

/**
 * Server → players near a temple: the arena's state for fog and other rendering. Sent on changes and every half second
 * while a fight runs or a seal is filled; the client forgets a state that is not repeated ({@code ClientWardenArenas}).
 *
 * @param status  ordinal of {@code WardenArena.Status}
 * @param phase   the warden's phase, from 1
 * @param filled  bit i: seal pedestal i is filled
 * @param values  the warden's own numbers ({@code WardenArena.setValue}), length {@code WardenArena.VALUES}
 */
public record WardenArenaPayload(String arena, WardenKind kind, BlockPos origin, Direction facing, int status, int phase,
                                 int filled, float[] values) implements CustomPacketPayload {
    public static final Type<WardenArenaPayload> TYPE = new Type<>(CorruptedAdventure.id("warden_arena"));

    public static final StreamCodec<ByteBuf, WardenArenaPayload> STREAM_CODEC = StreamCodec.of(
            (buffer, payload) -> {
                ByteBufCodecs.STRING_UTF8.encode(buffer, payload.arena);
                VarInt.write(buffer, payload.kind.ordinal());
                buffer.writeLong(payload.origin.asLong());
                buffer.writeByte(payload.facing.get2DDataValue());
                buffer.writeByte(payload.status);
                buffer.writeByte(payload.phase);
                buffer.writeByte(payload.filled);
                for (int i = 0; i < WardenArena.VALUES; i++) {
                    buffer.writeFloat(payload.values[i]);
                }
            },
            buffer -> {
                String arena = ByteBufCodecs.STRING_UTF8.decode(buffer);
                WardenKind kind = WardenKind.values()[VarInt.read(buffer)];
                BlockPos origin = BlockPos.of(buffer.readLong());
                Direction facing = Direction.from2DDataValue(buffer.readByte());
                int status = buffer.readByte();
                int phase = buffer.readByte();
                int filled = buffer.readByte();
                float[] values = new float[WardenArena.VALUES];
                for (int i = 0; i < values.length; i++) {
                    values[i] = buffer.readFloat();
                }
                return new WardenArenaPayload(arena, kind, origin, facing, status, phase, filled, values);
            });

    @Override
    public Type<WardenArenaPayload> type() {
        return TYPE;
    }
}
