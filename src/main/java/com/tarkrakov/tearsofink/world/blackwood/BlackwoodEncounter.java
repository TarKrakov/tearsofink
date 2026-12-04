package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.item.BerengarRewardItem;
import com.tarkrakov.tearsofink.entity.berengar.BerengarEncounter;
import com.tarkrakov.tearsofink.entity.berengar.BerengarEntity;
import com.tarkrakov.tearsofink.pantheon.BerengarMusic;
import com.tarkrakov.tearsofink.pantheon.PantheonAltar;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.List;
import java.util.UUID;

public final class BlackwoodEncounter extends SavedData {
    private static final Factory<BlackwoodEncounter> FACTORY = new Factory<>(BlackwoodEncounter::new, BlackwoodEncounter::load, null);
    private static final String WORLD_BOSS = "toi_blackwood_berengar";
    private static final int EMPTY_GRACE = 60;
    private static final int RETRY_TICKS = 100;

    private enum Phase { WAITING, RESERVED, FIGHT, FINALE, WON }

    private Phase phase = Phase.WAITING;
    private UUID bossId;
    private BlackwoodBattleBoundary boundary;
    private int road = -1;
    private boolean relicDelivered;
    private boolean recovered;
    private long retryAt;
    private int emptyTicks;
    private final Set<UUID> participants = new HashSet<>();
    private final Set<UUID> pendingRewards = new HashSet<>();
    private final Set<UUID> cancelledTriggers = new HashSet<>();
    private final ArrayDeque<Long> openings = new ArrayDeque<>();

    private BlackwoodEncounter() {}

    static void init() {
        BlackwoodBattleBoundary.init();
        ServerTickEvents.END_WORLD_TICK.register(level -> {
            var world = BlackwoodWall.world(level);
            if (world != null) of(level).tick(world);
        });
        ServerChunkEvents.CHUNK_LOAD.register((level, chunk) -> {
            var world = BlackwoodWall.world(level);
            if (world == null) return;
            BlackwoodWall.observeChunk(world, chunk);
            long key = chunk.getPos().toLong();
            var data = of(level);
            if (data.won() && world.plan.grates().containsKey(key)) data.openings.add(key);
        });
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> {
            if (!(entity instanceof BerengarEntity) || !entity.getTags().contains(WORLD_BOSS)) return;
            if (!ModDimensions.isLands(level) || !of(level).owns(entity.getUUID())) entity.discard();
        });
    }

    static BlackwoodEncounter of(ServerLevel level) {
        var data = level.getDataStorage().computeIfAbsent(FACTORY, "tearsofink_blackwood_encounter");
        if (!data.recovered) {
            data.recovered = true;
            if (!data.won() && data.phase != Phase.WAITING) data.clear();
        }
        return data;
    }

    static BlackwoodBattleBoundary boundary(ServerLevel level) {
        return BlackwoodWall.world(level) == null ? null : of(level).boundary;
    }

    boolean won() { return phase == Phase.WON; }
    private boolean owns(UUID id) { return phase != Phase.WAITING && !won() && id.equals(bossId); }

    static boolean opened(ServerLevel level) { return of(level).won(); }

    /** Sanctuary catch-up is locked until the shared story victory. */
    public static boolean storyDefeated(MinecraftServer server) {
        ServerLevel lands = ModDimensions.lands(server);
        return lands != null && of(lands).won();
    }

    private static BlackwoodEncounter load(CompoundTag tag, HolderLookup.Provider access) {
        var data = new BlackwoodEncounter();
        data.phase = Phase.valueOf(tag.getString("Phase"));
        data.bossId = tag.hasUUID("Boss") ? tag.getUUID("Boss") : null;
        data.road = tag.getInt("Road");
        data.relicDelivered = tag.getBoolean("RelicDelivered");
        for (Tag entry : tag.getList("PendingRewards", Tag.TAG_STRING)) {
            try { data.pendingRewards.add(UUID.fromString(entry.getAsString())); }
            catch (IllegalArgumentException ex) { TearsOfInk.LOGGER.warn("Invalid Berengar reward UUID", ex); }
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider access) {
        tag.putString("Phase", phase.name());
        if (bossId != null) tag.putUUID("Boss", bossId);
        tag.putInt("Road", road);
        tag.putBoolean("RelicDelivered", relicDelivered);
        ListTag rewards = new ListTag();
        for (UUID id : pendingRewards) rewards.add(StringTag.valueOf(id.toString()));
        tag.put("PendingRewards", rewards);
        return tag;
    }

    private void tick(BlackwoodWall.World world) {
        var level = world.level;
        BlackwoodAccess.tick(world);
        if (won()) {
            if (!pendingRewards.isEmpty() && level.getGameTime() % 20 == 0) {
                for (UUID id : List.copyOf(pendingRewards)) {
                    ServerPlayer player = level.getServer().getPlayerList().getPlayer(id);
                    if (player != null && BerengarRewardItem.deliver(player)) {
                        pendingRewards.remove(id);
                        setDirty();
                    }
                }
            }
            for (int i = 0; i < 2 && !openings.isEmpty(); i++) open(world, openings.removeFirst());
            if (!relicDelivered && level.getGameTime() % 20 == 0 && PantheonAltar.deliverBlackwoodRelic(level.getServer())) {
                relicDelivered = true;
                setDirty();
            }
            return;
        }
        if (phase == Phase.WAITING) {
            var players = level.players();
            if (players.isEmpty()) {
                cancelledTriggers.clear();
                return;
            }
            cancelledTriggers.removeIf(id -> players.stream().noneMatch(player -> id.equals(player.getUUID()) && eligible(player)
                    && world.plan.gates().stream().anyMatch(gate -> gate.trigger(player.blockPosition()))));
            if (level.getGameTime() < retryAt) return;
            for (var gate : world.plan.gates()) {
                boolean approached = false;
                for (var player : players) {
                    if (eligible(player) && !cancelledTriggers.contains(player.getUUID()) && gate.trigger(player.blockPosition())) {
                        approached = true;
                        break;
                    }
                }
                if (approached && BlackwoodWall.ready(world, gate)) {
                    start(level, gate);
                    return;
                }
            }
            return;
        }
        var boss = boss(level);
        var gate = world.plan.gates().get(road);
        if (boss == null || !boss.isAlive()) {
            abort(level);
            return;
        }
        var activePlayers = opponents(level, gate);
        if (phase == Phase.FIGHT) for (ServerPlayer player : activePlayers) participants.add(player.getUUID());
        if (activePlayers.isEmpty()) {
            if (++emptyTicks >= EMPTY_GRACE) abort(level);
            return;
        }
        emptyTicks = 0;
        if (phase == Phase.FIGHT && boss.lethalPending()) {
            phase = Phase.FINALE;
            setDirty();
            boss.beginFinale();
        } else if (phase == Phase.FINALE && boss.finaleComplete()) {
            pendingRewards.addAll(participants);
            participants.clear();
            phase = Phase.WON;
            boundary = null;
            bossId = null;
            setDirty();
            level.getDataStorage().save();
            boss.discard();
            openings.addAll(world.plan.grates().keySet());
            TearsOfInk.LOGGER.info("Blackwood Berengar defeated at gate {}", road + 1);
        } else if (!gate.arena(boss.blockPosition()) && !boss.introducing()) {
            abort(level);
        }
    }

    private void start(ServerLevel level, BlackwoodPlan.Gate gate) {
        phase = Phase.RESERVED;
        road = gate.road();
        setDirty();
        var boss = ModMobs.BERENGAR.create(level);
        if (boss == null) {
            abort(level);
            return;
        }
        bossId = boss.getUUID();
        boss.addTag(WORLD_BOSS);
        boss.setPersistenceRequired();
        boss.setEncounter(new BerengarEncounter() {
            @Override public List<ServerPlayer> opponents() { return BlackwoodEncounter.opponents(level, gate); }
            @Override public boolean allows(Vec3 pos) {
                return gate.arena(BlockPos.containing(pos)) || boss.introducing() && gate.entrance(pos);
            }
            @Override public Vec3 entranceLanding() { return Vec3.atBottomCenterOf(gate.landing()); }
            @Override public boolean elevatedEntrance() { return true; }
        });
        Vec3 at = Vec3.atBottomCenterOf(gate.launch());
        boss.moveTo(at.x, at.y, at.z, gate.outward().toYRot(), 0);
        boss.beginFight(opponents(level, gate).size());
        if (!boss.introducing() || !level.addFreshEntity(boss)) {
            TearsOfInk.LOGGER.warn("Blackwood entrance blocked at gate {} ({} to {})", road + 1, gate.launch(), gate.landing());
            boss.discard();
            abort(level);
            return;
        }
        participants.clear();
        for (ServerPlayer player : opponents(level, gate)) participants.add(player.getUUID());
        phase = Phase.FIGHT;
        boundary = new BlackwoodBattleBoundary(level, gate, bossId);
        setDirty();
        TearsOfInk.LOGGER.info("Blackwood Berengar activated at gate {} ({})", road + 1, bossId);
    }

    boolean abort(ServerLevel level) {
        if (phase == Phase.WAITING || won()) return false;
        var boss = boss(level);
        var plan = BlackwoodWall.plan(level);
        if (plan != null && road >= 0) {
            var gate = plan.gates().get(road);
            for (var player : level.players()) {
                if (gate.trigger(player.blockPosition())) cancelledTriggers.add(player.getUUID());
            }
        }
        clear();
        retryAt = level.getGameTime() + RETRY_TICKS;
        if (boss != null) boss.discard();
        return true;
    }

    private void clear() {
        phase = Phase.WAITING;
        participants.clear();
        boundary = null;
        road = -1;
        bossId = null;
        emptyTicks = 0;
        setDirty();
    }

    private BerengarEntity boss(ServerLevel level) {
        return bossId != null && level.getEntity(bossId) instanceof BerengarEntity boss ? boss : null;
    }

    private static List<ServerPlayer> opponents(ServerLevel level, BlackwoodPlan.Gate gate) {
        return level.players().stream().filter(p -> eligible(p) && gate.arena(p.blockPosition())).toList();
    }

    private static boolean eligible(ServerPlayer player) { return player.isAlive() && !player.isSpectator() && !player.isCreative(); }

    private void open(BlackwoodWall.World world, long key) {
        var pos = new ChunkPos(key);
        var chunk = world.level.getChunkSource().getChunkNow(pos.x, pos.z);
        if (chunk == null) return;
        for (var at : world.plan.grates().getOrDefault(key, List.of())) BlackwoodWall.openGrate(world.level, at);
    }

    public static BerengarMusic.Score score(MinecraftServer server) {
        var level = ModDimensions.lands(server);
        var world = level == null ? null : BlackwoodWall.world(level);
        if (world == null) return null;
        var fight = of(level);
        var boss = fight.boss(level);
        if (boss == null || fight.phase != Phase.FIGHT && fight.phase != Phase.FINALE) return null;
        var stage = fight.phase == Phase.FINALE ? BerengarMusic.Stage.FINALE : boss.musicStage();
        return new BerengarMusic.Score(boss.getUUID(), stage, opponents(level, world.plan.gates().get(fight.road)));
    }

    String status(ServerLevel level) {
        var boss = boss(level);
        return phase + (road < 0 ? "" : " gate=" + (road + 1)) + (won() ? " relic=" + (relicDelivered ? "delivered" : "pending") : "")
                + (boss == null ? "" : " hp=" + boss.getHealth() + " " + boss.combatStatus());
    }
}
