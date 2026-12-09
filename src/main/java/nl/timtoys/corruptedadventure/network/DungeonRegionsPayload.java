package nl.timtoys.corruptedadventure.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.List;
import java.util.Optional;

/**
 * Server → players near a dungeon: its fog and sound regions in world coordinates, sent when a player comes near (the
 * runtime, D4). An empty list clears them. Contract (D1·0): not registered until D4 does.
 */
public record DungeonRegionsPayload(WardenKind kind, List<Region> regions) implements CustomPacketPayload {
    public static final Type<DungeonRegionsPayload> TYPE = new Type<>(CorruptedAdventure.id("dungeon_regions"));

    static final StreamCodec<ByteBuf, WardenKind> KIND = ByteBufCodecs.idMapper(i -> WardenKind.values()[i], WardenKind::ordinal);
    private static final StreamCodec<ByteBuf, BoundingBox> BOX = StreamCodec.of(
            (buffer, box) -> {
                buffer.writeInt(box.minX());
                buffer.writeInt(box.minY());
                buffer.writeInt(box.minZ());
                buffer.writeInt(box.maxX());
                buffer.writeInt(box.maxY());
                buffer.writeInt(box.maxZ());
            },
            buffer -> new BoundingBox(buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readInt(),
                    buffer.readInt(), buffer.readInt()));

    /** One region: {@code fog} names a fog preset of the client, {@code density} 0 to 1. */
    public record Region(String id, BoundingBox worldBox, String fog, float density, Optional<ResourceLocation> ambient) {
        public static final StreamCodec<ByteBuf, Region> STREAM_CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, Region::id,
                BOX, Region::worldBox,
                ByteBufCodecs.STRING_UTF8, Region::fog,
                ByteBufCodecs.FLOAT, Region::density,
                ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs::optional), Region::ambient,
                Region::new);
    }

    public static final StreamCodec<ByteBuf, DungeonRegionsPayload> STREAM_CODEC = StreamCodec.composite(
            KIND, DungeonRegionsPayload::kind,
            Region.STREAM_CODEC.apply(ByteBufCodecs.list()), DungeonRegionsPayload::regions,
            DungeonRegionsPayload::new);

    public DungeonRegionsPayload {
        regions = List.copyOf(regions);
    }

    @Override
    public Type<DungeonRegionsPayload> type() {
        return TYPE;
    }
}
