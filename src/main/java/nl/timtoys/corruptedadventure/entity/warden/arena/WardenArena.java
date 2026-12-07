package nl.timtoys.corruptedadventure.entity.warden.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.network.WardenArenaPayload;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * One temple's fight (server): the seal pedestals, the awakening, the gates, who takes part, the credit and the restore.
 * Saved in {@link WardenArenas}.
 * <p>
 * Rules (fase-4-zegelwachters-concept.md 4, 6, 8): the fourth key wakes the warden; every survival player inside then
 * fights. Dying puts you out (no credit); being thrown out keeps the credit; whoever comes in later is put out again.
 * Nobody left, and the gates open, the arena is restored and the warden sleeps healed. Victory breaks the seal for
 * everyone who fought and did not die, and gives them experience.
 */
public final class WardenArena {
    public enum Status {
        IDLE, FIGHT, VICTORY
    }

    /** What became of a participant. */
    public enum Fate {
        FIGHTING, EJECTED, DEAD
    }

    /** Free numbers a warden syncs to the client (fog radius, storm radius, flooded or not). */
    public static final int VALUES = 8;
    private static final int ALL_SEALS = (1 << TempleLayout.PEDESTALS) - 1;
    private static final int STATUE_CHECK_TICKS = 20;
    private static final int SYNC_TICKS = 10;
    private static final int ALL_OUT_TICKS = 40;
    private static final double SYNC_RANGE = 128.0;

    private final String id;
    private final WardenKind kind;
    private final WardenDefinition definition;
    private final WardenSite site;
    private final Runnable dirty;
    private Status status = Status.IDLE;
    @Nullable
    private UUID wardenId;
    private int filled;
    private final Map<UUID, Fate> participants = new LinkedHashMap<>();
    @Nullable
    private ArenaSnapshot snapshot;
    /** The fight is over and the snapshot is still going back, a bit per tick. */
    private boolean restoring;
    private int emptyTicks;
    private int victoryTicks;
    /** Woken by command with nobody inside: it does not give up by itself. */
    private boolean forced;
    private final float[] values = new float[VALUES];

    // Not saved.
    private final Set<UUID> present = new HashSet<>();
    @Nullable
    private ServerBossEvent bossBar;
    private int ticks;
    private boolean syncNow;
    @Nullable
    private List<BoundingBox> protectedBoxes;

    WardenArena(String id, WardenKind kind, WardenDefinition definition, WardenSite site, Runnable dirty) {
        this.id = id;
        this.kind = kind;
        this.definition = definition;
        this.site = site;
        this.dirty = dirty;
    }

    public String id() {
        return id;
    }

    public WardenKind kind() {
        return kind;
    }

    public WardenSite site() {
        return site;
    }

    public TempleDesign temple() {
        return definition.temple().get();
    }

    public TempleLayout layout() {
        return temple().layout();
    }

    public Status status() {
        return status;
    }

    public boolean isIdle() {
        return status == Status.IDLE;
    }

    public boolean isFighting() {
        return status == Status.FIGHT;
    }

    /** Asleep again but blocks are still going back: no ritual until then. */
    public boolean isRestoring() {
        return restoring;
    }

    /** Bit {@code i}: pedestal {@code i} holds its key. */
    public int filledPedestals() {
        return filled;
    }

    @Nullable
    public Fate fate(UUID player) {
        return participants.get(player);
    }

    public boolean isCurrent(SealWarden warden) {
        return warden.getUUID().equals(wardenId);
    }

    @Nullable
    public SealWarden warden(ServerLevel level) {
        return wardenId != null && level.getEntity(wardenId) instanceof SealWarden warden ? warden : null;
    }

    public boolean isInArena(Vec3 world) {
        return temple().inArena(site.local(world));
    }

    public BlockPos pedestal(int index) {
        return site.world(layout().pedestals().get(index));
    }

    /** The index of the pedestal at {@code pos}, or -1. */
    public int pedestalAt(BlockPos pos) {
        for (int i = 0; i < TempleLayout.PEDESTALS; i++) {
            if (pedestal(i).equals(pos)) {
                return i;
            }
        }
        return -1;
    }

    public Vec3 exit() {
        return Vec3.atBottomCenterOf(site.world(layout().exit()));
    }

    public Vec3 statuePosition() {
        return Vec3.atBottomCenterOf(site.world(layout().statue()));
    }

    /** The participants still fighting, alive and inside right now. */
    public List<ServerPlayer> fighters(ServerLevel level) {
        List<ServerPlayer> result = new ArrayList<>();
        participants.forEach((uuid, fate) -> {
            if (fate == Fate.FIGHTING && level.getPlayerByUUID(uuid) instanceof ServerPlayer player
                    && player.isAlive() && !player.isSpectator() && isInArena(player.position())) {
                result.add(player);
            }
        });
        return result;
    }

    /** A number for the client's rendering; synced at once when it changes by more than a hair. */
    public void setValue(int index, float value) {
        if (Math.abs(values[index] - value) > 1.0E-3F) {
            values[index] = value;
            syncNow = true;
            dirty.run();
        }
    }

    public float value(int index) {
        return values[index];
    }

    // ------------------------------------------------------------------------------------------------ ritual

    /** A player offers what is in their hand to pedestal {@code index}. */
    public void offer(ServerLevel level, ServerPlayer player, int index, ItemStack stack) {
        if (status != Status.IDLE || restoring || (filled & 1 << index) != 0 || !stack.is(kind.keyItem())) {
            return;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            player.displayClientMessage(Component.translatable("message.corruptedadventure.warden.peaceful"), true);
            return;
        }
        stack.consume(1, player);
        filled |= 1 << index;
        setPedestal(level, index, true);
        BlockPos pos = pedestal(index);
        level.playSound(null, pos, SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.BLOCKS, 1.0F, 0.7F);
        syncNow = true;
        dirty.run();
        if (filled == ALL_SEALS) {
            wake(level, false);
        }
    }

    /** A fighter touches a pedestal during the fight. */
    public void touch(ServerLevel level, ServerPlayer player, int index) {
        SealWarden warden = warden(level);
        if (status == Status.FIGHT && warden != null && fighters(level).contains(player)) {
            warden.onPedestalUsed(player, index);
        }
    }

    private void setPedestal(ServerLevel level, int index, boolean full) {
        BlockPos pos = pedestal(index);
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof SealPedestalBlock) {
            level.setBlock(pos, state.setValue(SealPedestalBlock.FILLED, full), Block.UPDATE_CLIENTS);
        }
    }

    // ------------------------------------------------------------------------------------------------ fight

    /**
     * Wakes the warden: the arena is saved, the gates close and everyone inside takes part. False when it is not asleep
     * or the world is peaceful.
     */
    public boolean wake(ServerLevel level, boolean byCommand) {
        if (status != Status.IDLE || restoring || level.getDifficulty() == Difficulty.PEACEFUL) {
            return false;
        }
        SealWarden warden = warden(level);
        if (warden == null || !warden.isAlive()) {
            warden = spawnWarden(level);
        }
        if (warden == null) {
            return false;
        }
        participants.clear();
        for (ServerPlayer player : level.players()) {
            if (canFight(player) && isInArena(player.position())) {
                participants.put(player.getUUID(), Fate.FIGHTING);
            }
        }
        forced = byCommand && participants.isEmpty();
        List<BoundingBox> boxes = new ArrayList<>();
        layout().restore().forEach(box -> boxes.add(site.world(box)));
        layout().gates().forEach(gate -> boxes.add(site.world(gate.box())));
        snapshot = ArenaSnapshot.capture(level, boxes);
        status = Status.FIGHT;
        emptyTicks = 0;
        closeGates(level);
        warden.awaken();
        BlockPos statue = site.world(layout().statue());
        level.playSound(null, statue, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5F, 0.6F);
        syncNow = true;
        dirty.run();
        return true;
    }

    private static boolean canFight(Player player) {
        return player.isAlive() && !player.isSpectator() && !player.isCreative();
    }

    private void closeGates(ServerLevel level) {
        for (TempleLayout.Gate gate : layout().gates()) {
            BoundingBox box = site.world(gate.box());
            for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
                if (level.getBlockState(pos).canBeReplaced()) {
                    level.setBlock(pos, gate.closed().rotate(level, pos, site.rotation()),
                            Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
        }
        // Whoever stood in a gate steps in.
        for (ServerPlayer player : level.players()) {
            if (participants.containsKey(player.getUUID()) && !level.noCollision(player)) {
                Vec3 inward = statuePosition().subtract(player.position()).multiply(1.0, 0.0, 1.0).normalize();
                for (int step = 1; step <= 6; step++) {
                    Vec3 to = player.position().add(inward.scale(step));
                    if (level.noCollision(player, player.getBoundingBox().move(to.subtract(player.position())))) {
                        player.teleportTo(to.x, to.y, to.z);
                        break;
                    }
                }
            }
        }
    }

    /** Throws a fighter out to the exit; they keep their credit and cannot come back this fight. */
    public void eject(ServerLevel level, ServerPlayer player) {
        if (status != Status.FIGHT || participants.get(player.getUUID()) != Fate.FIGHTING) {
            return;
        }
        participants.put(player.getUUID(), Fate.EJECTED);
        leave(level, player);
        putOut(player);
        player.displayClientMessage(Component.translatable("message.corruptedadventure.warden.thrown_out"), true);
        dirty.run();
    }

    private void putOut(ServerPlayer player) {
        Vec3 exit = exit();
        player.stopRiding();
        player.teleportTo(exit.x, exit.y, exit.z);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.hurtMarked = true;
    }

    void died(ServerLevel level, ServerPlayer player) {
        if (status == Status.FIGHT && participants.get(player.getUUID()) == Fate.FIGHTING) {
            participants.put(player.getUUID(), Fate.DEAD);
            leave(level, player);
            dirty.run();
        }
    }

    /** A participant wherever they are now (another dimension too); the level lookup serves GameTest mocks. */
    @Nullable
    private static ServerPlayer online(ServerLevel level, UUID uuid) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(uuid);
        return player != null ? player : level.getPlayerByUUID(uuid) instanceof ServerPlayer here ? here : null;
    }

    /** Whether the arena keeps a definition other than its kind's (tests); such an arena is not saved. */
    boolean hasOwnDefinition() {
        return definition != kind.definition();
    }

    /** A player is no longer in the fight (also at logout): the warden takes its effects off. */
    void leave(ServerLevel level, ServerPlayer player) {
        if (present.remove(player.getUUID())) {
            SealWarden warden = warden(level);
            if (warden != null) {
                warden.onFighterLeft(player);
            }
        }
    }

    /** The warden fell: the seal breaks for everyone who fought and lived; the restore follows after the body. */
    public void victory(ServerLevel level, SealWarden warden) {
        if (status != Status.FIGHT || !isCurrent(warden)) {
            return;
        }
        status = Status.VICTORY;
        victoryTicks = ServerConfig.WARDENS.victorySeconds.get() * 20;
        participants.forEach((uuid, fate) -> {
            if (fate == Fate.DEAD) {
                return;
            }
            ServerPlayer player = online(level, uuid);
            if (player != null) {
                WardenArenas.credit(player, kind);
            } else {
                WardenArenas.creditLater(level, uuid, kind);
            }
        });
        releaseFighters(level);
        closeBossBar();
        syncNow = true;
        dirty.run();
    }

    private void releaseFighters(ServerLevel level) {
        for (UUID uuid : List.copyOf(present)) {
            ServerPlayer player = online(level, uuid);
            if (player != null) {
                leave(level, player);
            }
        }
        present.clear();
    }

    /** Ends whatever is going on: arena restored, pedestals empty, the warden a healed statue. */
    public void reset(ServerLevel level) {
        releaseFighters(level);
        SealWarden warden = warden(level);
        if (status == Status.VICTORY) {
            // The old one is dead or gone: the next statue is a new one.
            if (warden != null && warden.isDeadOrDying()) {
                warden.discard();
            }
            wardenId = null;
            warden = null;
        }
        status = Status.IDLE;
        if (snapshot != null) {
            restoring = true;
            stepRestore(level, ServerConfig.WARDENS.restoreBlocksPerTick.get());
        }
        filled = 0;
        for (int i = 0; i < TempleLayout.PEDESTALS; i++) {
            setPedestal(level, i, false);
        }
        participants.clear();
        forced = false;
        emptyTicks = 0;
        Arrays.fill(values, 0.0F);
        closeBossBar();
        if (warden != null) {
            warden.sleep();
            returnToStatue(warden);
        }
        dirty.run();
        sync(level);
    }

    private void stepRestore(ServerLevel level, int maxChanges) {
        if (snapshot == null || snapshot.restore(level, maxChanges)) {
            snapshot = null;
            restoring = false;
            dirty.run();
        }
        liftOut(level);
    }

    /** Puts back everything that is still waiting, now. */
    void finishRestore(ServerLevel level) {
        if (restoring) {
            stepRestore(level, Integer.MAX_VALUE);
        }
    }

    /** Whoever is inside a restored block stands on top of it, or outside. */
    private void liftOut(ServerLevel level) {
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || !isInArena(player.position()) || level.noCollision(player)) {
                continue;
            }
            boolean freed = false;
            for (int up = 1; up <= 16 && !freed; up++) {
                if (level.noCollision(player, player.getBoundingBox().move(0.0, up, 0.0))) {
                    player.teleportTo(player.getX(), player.getY() + up, player.getZ());
                    player.resetFallDistance();
                    freed = true;
                }
            }
            if (!freed) {
                putOut(player);
            }
        }
    }

    public void returnToStatue(SealWarden warden) {
        Vec3 at = statuePosition();
        float yaw = site.facing().toYRot();
        warden.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        warden.setYBodyRot(yaw);
        warden.setYHeadRot(yaw);
        warden.setDeltaMovement(Vec3.ZERO);
        warden.getNavigation().stop();
    }

    @Nullable
    private SealWarden spawnWarden(ServerLevel level) {
        SealWarden warden = definition.entity().get().create(level);
        if (warden == null) {
            return null;
        }
        warden.setArena(id);
        returnToStatue(warden);
        wardenId = warden.getUUID();
        dirty.run();
        return level.addFreshEntity(warden) ? warden : null;
    }

    // ------------------------------------------------------------------------------------------------ tick

    void tick(ServerLevel level) {
        ticks++;
        if (restoring) {
            stepRestore(level, ServerConfig.WARDENS.restoreBlocksPerTick.get());
        }
        switch (status) {
            case IDLE -> tickIdle(level);
            case FIGHT -> tickFight(level);
            case VICTORY -> {
                if (--victoryTicks <= 0) {
                    reset(level);
                }
            }
        }
        if (syncNow || (status != Status.IDLE || filled != 0) && ticks % SYNC_TICKS == 0) {
            sync(level);
        }
    }

    /** A statue stands there whenever the place is loaded. */
    private void tickIdle(ServerLevel level) {
        if (ticks % STATUE_CHECK_TICKS != 0) {
            return;
        }
        BlockPos statue = site.world(layout().statue());
        if (!level.isPositionEntityTicking(statue) || !level.areEntitiesLoaded(ChunkPos.asLong(statue))) {
            return;
        }
        SealWarden warden = warden(level);
        if (warden == null || !warden.isAlive()) {
            spawnWarden(level);
        }
    }

    private void tickFight(ServerLevel level) {
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            reset(level);
            return;
        }
        for (ServerPlayer player : List.copyOf(level.players())) {
            if (canFight(player) && participants.get(player.getUUID()) != Fate.FIGHTING && isInArena(player.position())) {
                putOut(player);
            }
        }
        List<ServerPlayer> fighting = fighters(level);
        Set<UUID> now = new HashSet<>();
        fighting.forEach(player -> now.add(player.getUUID()));
        for (UUID uuid : List.copyOf(present)) {
            ServerPlayer player = now.contains(uuid) ? null : online(level, uuid);
            if (player != null) {
                leave(level, player);
            }
        }
        present.clear();
        present.addAll(now);
        updateBossBar(level);
        if (!fighting.isEmpty() || forced) {
            emptyTicks = 0;
            return;
        }
        emptyTicks++;
        boolean someoneMayReturn = participants.containsValue(Fate.FIGHTING);
        int limit = someoneMayReturn ? ServerConfig.WARDENS.absentSeconds.get() * 20 : ALL_OUT_TICKS;
        if (emptyTicks >= limit) {
            reset(level);
        }
    }

    private void updateBossBar(ServerLevel level) {
        if (bossBar == null) {
            bossBar = new ServerBossEvent(kind.title(), kind.barColor(), BossEvent.BossBarOverlay.PROGRESS);
        }
        SealWarden warden = warden(level);
        if (warden != null) {
            bossBar.setProgress(warden.getHealth() / warden.getMaxHealth());
        }
        Set<ServerPlayer> watch = new HashSet<>();
        participants.forEach((uuid, fate) -> {
            if (fate != Fate.DEAD && level.getPlayerByUUID(uuid) instanceof ServerPlayer player) {
                watch.add(player);
            }
        });
        // Creative onlookers see it too.
        level.players().stream().filter(player -> player.isCreative() && isInArena(player.position())).forEach(watch::add);
        for (ServerPlayer player : List.copyOf(bossBar.getPlayers())) {
            if (!watch.contains(player)) {
                bossBar.removePlayer(player);
            }
        }
        watch.forEach(bossBar::addPlayer);
    }

    void closeBossBar() {
        if (bossBar != null) {
            bossBar.removeAllPlayers();
            bossBar = null;
        }
    }

    private void sync(ServerLevel level) {
        syncNow = false;
        SealWarden warden = warden(level);
        WardenArenaPayload payload = new WardenArenaPayload(id, kind, site.origin(), site.facing(), status.ordinal(),
                warden == null ? 1 : warden.phase(), filled, values.clone());
        Vec3 middle = Vec3.atCenterOf(site.origin());
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(middle) <= SYNC_RANGE * SYNC_RANGE && player.connection.hasChannel(payload.type())) {
                PacketDistributor.sendToPlayer(player, payload);
            }
        }
    }

    /** Whether a block position lies in the protected temple. */
    public boolean protects(BlockPos pos) {
        if (protectedBoxes == null) {
            protectedBoxes = layout().protect().stream().map(site::world).toList();
        }
        for (BoundingBox box : protectedBoxes) {
            if (box.isInside(pos)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ NBT

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putString("warden", kind.getSerializedName());
        tag.put("site", site.save());
        tag.putInt("status", status.ordinal());
        if (wardenId != null) {
            tag.putUUID("entity", wardenId);
        }
        tag.putInt("filled", filled);
        ListTag list = new ListTag();
        participants.forEach((uuid, fate) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("player", uuid);
            entry.putInt("fate", fate.ordinal());
            list.add(entry);
        });
        tag.put("participants", list);
        if (snapshot != null) {
            tag.put("snapshot", snapshot.save());
        }
        tag.putBoolean("restoring", restoring);
        tag.putInt("victoryTicks", victoryTicks);
        tag.putBoolean("forced", forced);
        for (int i = 0; i < VALUES; i++) {
            tag.putFloat("value" + i, values[i]);
        }
        return tag;
    }

    static WardenArena load(CompoundTag tag, HolderLookup.Provider registries, Runnable dirty) {
        WardenKind kind = WardenKind.byName(tag.getString("warden"));
        WardenArena arena = new WardenArena(tag.getString("id"), kind, kind.definition(),
                WardenSite.load(tag.getCompound("site")), dirty);
        arena.status = Status.values()[Math.floorMod(tag.getInt("status"), Status.values().length)];
        arena.wardenId = tag.hasUUID("entity") ? tag.getUUID("entity") : null;
        arena.filled = tag.getInt("filled");
        for (Tag element : tag.getList("participants", Tag.TAG_COMPOUND)) {
            CompoundTag entry = (CompoundTag) element;
            arena.participants.put(entry.getUUID("player"), Fate.values()[Math.floorMod(entry.getInt("fate"), Fate.values().length)]);
        }
        if (tag.contains("snapshot")) {
            arena.snapshot = ArenaSnapshot.load(tag.getCompound("snapshot"), registries);
        }
        arena.restoring = tag.getBoolean("restoring") && arena.snapshot != null;
        arena.victoryTicks = tag.getInt("victoryTicks");
        arena.forced = tag.getBoolean("forced");
        for (int i = 0; i < VALUES; i++) {
            arena.values[i] = tag.getFloat("value" + i);
        }
        return arena;
    }
}
