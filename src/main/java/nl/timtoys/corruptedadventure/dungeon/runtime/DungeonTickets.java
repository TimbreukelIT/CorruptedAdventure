package nl.timtoys.corruptedadventure.dungeon.runtime;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.world.chunk.RegisterTicketControllersEvent;
import net.neoforged.neoforge.common.world.chunk.TicketController;
import nl.timtoys.corruptedadventure.CorruptedAdventure;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

/**
 * Chunk tickets of a running dungeon ({@link DungeonContext#holdChunks}): an encounter keeps the chunks of the sections
 * with players in them loaded and ticking, at most 5 x 5 per dungeon, so a fight does not freeze half-way when its
 * players step to the edge of the simulation distance. Let go when the owner says so, when nobody has been near for a
 * minute, and at every server start (tickets are never kept over a restart).
 */
final class DungeonTickets {
    static final int MAX_CHUNKS = 25;
    private static final TicketController CONTROLLER = new TicketController(CorruptedAdventure.id("dungeon"),
            (level, helper) -> {
                helper.getEntityTickets().keySet().forEach(helper::removeAllTickets);
                helper.getBlockTickets().keySet().forEach(helper::removeAllTickets);
            });

    private DungeonTickets() {
    }

    static void register(IEventBus modBus) {
        modBus.addListener(RegisterTicketControllersEvent.class, event -> event.register(CONTROLLER));
    }

    static void hold(DungeonInstance dungeon, String owner, boolean hold) {
        release(dungeon, owner);
        if (!hold) {
            return;
        }
        // Shared by every owner of the dungeon: at most MAX_CHUNKS together.
        LongSet union = new LongOpenHashSet();
        dungeon.tickets.values().forEach(union::addAll);
        LongSet chunks = new LongLinkedOpenHashSet();
        for (SectionSnapshot section : dungeon.sections().values()) {
            if (!section.players().isEmpty()) {
                section.zone().forEach(box -> addChunks(chunks, union, box));
            }
        }
        if (chunks.isEmpty()) {
            List<ServerPlayer> near = dungeon.near();
            for (ServerPlayer player : near) {
                ChunkPos at = player.chunkPosition();
                addChunks(chunks, union, new BoundingBox(at.getMinBlockX() - 16, 0, at.getMinBlockZ() - 16,
                        at.getMaxBlockX() + 16, 0, at.getMaxBlockZ() + 16));
            }
        }
        if (chunks.isEmpty()) {
            return;
        }
        UUID ticket = ticket(dungeon, owner);
        ServerLevel level = dungeon.level();
        chunks.forEach(chunk -> CONTROLLER.forceChunk(level, ticket, ChunkPos.getX(chunk), ChunkPos.getZ(chunk), true, true));
        dungeon.tickets.put(owner, chunks);
    }

    private static void addChunks(LongSet chunks, LongSet union, BoundingBox box) {
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                long chunk = ChunkPos.asLong(x, z);
                if (union.contains(chunk) || union.size() < MAX_CHUNKS) {
                    union.add(chunk);
                    chunks.add(chunk);
                }
            }
        }
    }

    private static void release(DungeonInstance dungeon, String owner) {
        LongSet chunks = dungeon.tickets.remove(owner);
        if (chunks != null) {
            UUID ticket = ticket(dungeon, owner);
            chunks.forEach(chunk -> CONTROLLER.forceChunk(dungeon.level(), ticket, ChunkPos.getX(chunk), ChunkPos.getZ(chunk),
                    false, true));
        }
    }

    static void releaseAll(DungeonInstance dungeon) {
        for (String owner : List.copyOf(dungeon.tickets.keySet())) {
            release(dungeon, owner);
        }
    }

    private static UUID ticket(DungeonInstance dungeon, String owner) {
        return UUID.nameUUIDFromBytes((dungeon.id() + "/" + owner).getBytes(StandardCharsets.UTF_8));
    }
}
