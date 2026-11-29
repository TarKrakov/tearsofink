package com.tarkrakov.tearsofink.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static com.tarkrakov.tearsofink.entity.ThirstyRules.*;

/** Persistent ownership and territory, with rounds scoped to the currently ticking entities. */
final class ThirstyPacks extends SavedData {
    private static final Factory<ThirstyPacks> FACTORY = new Factory<>(ThirstyPacks::new, ThirstyPacks::load, null);
    private static final int CELL = PACK_SPACING, SCAN = 12, NO_PREY = 480, MIGRATION_RANGE = 112;
    private static final int PREY_PAUSE = 480, PLAYER_PAUSE = 110;

    private final Map<UUID, Pack> packs = new HashMap<>();
    private final Map<Long, Set<UUID>> cells = new HashMap<>();

    static final class Pack {
        final UUID id;
        final boolean natural;
        final Set<UUID> members = new LinkedHashSet<>();
        BlockPos center, destination;
        long quietUntil, migrateAt;
        long updated = Long.MIN_VALUE;
        UUID prey, announcedPrey;
        List<UUID> callers = List.of();
        long alarmAt;
        Round round;

        Pack(UUID id, BlockPos center, boolean natural) {
            this.id = id;
            this.center = center.immutable();
            this.natural = natural;
        }

        long screamAt(UUID member) {
            int index = callers.indexOf(member);
            return index < 0 ? Long.MAX_VALUE : alarmAt + index * 4L;
        }
    }

    static ThirstyPacks of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "toi_thirsty_packs");
    }

    Pack get(UUID id) {
        return packs.get(id);
    }

    Pack bind(UUID id, UUID member, BlockPos center, boolean natural) {
        Pack pack = packs.computeIfAbsent(id, key -> {
            Pack created = new Pack(key, center, natural);
            index(created);
            return created;
        });
        if (pack.members.add(member)) setDirty();
        return pack;
    }

    void remove(UUID id, UUID member) {
        Pack pack = packs.get(id);
        if (pack == null || !pack.members.remove(member)) return;
        if (pack.round != null) pack.round.remove(member);
        if (pack.members.isEmpty()) {
            unindex(pack);
            packs.remove(id);
        }
        setDirty();
    }

    private static int cell(int coordinate) {
        return Math.floorDiv(coordinate, CELL);
    }

    private static long key(int x, int z) {
        return (long) x << 32 | (z & 0xffffffffL);
    }

    private static long key(BlockPos center) {
        return key(cell(center.getX()), cell(center.getZ()));
    }

    private void index(Pack pack) {
        if (pack.natural) cells.computeIfAbsent(key(pack.center), ignored -> new HashSet<>()).add(pack.id);
    }

    private void unindex(Pack pack) {
        if (!pack.natural) return;
        long key = key(pack.center);
        Set<UUID> ids = cells.get(key);
        ids.remove(pack.id);
        if (ids.isEmpty()) cells.remove(key);
    }

    boolean separated(BlockPos center, UUID except) {
        int x = cell(center.getX()), z = cell(center.getZ());
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            for (UUID id : cells.getOrDefault(key(x + dx, z + dz), Set.of())) {
                if (!id.equals(except) && !separates(distanceSq(center, packs.get(id).center))) return false;
            }
        }
        return true;
    }

    static double distanceSq(BlockPos a, BlockPos b) {
        double x = a.getX() - b.getX(), z = a.getZ() - b.getZ();
        return x * x + z * z;
    }

    static LivingEntity prey(ServerLevel level, Pack pack) {
        return pack.prey != null && level.getEntity(pack.prey) instanceof LivingEntity living ? living : null;
    }

    static boolean available(ServerLevel level, Pack pack, LivingEntity candidate) {
        if (candidate == null || !candidate.isAlive() || candidate.isInvulnerable()
                || candidate instanceof ThirstyEntity || candidate instanceof Player p && (p.isCreative() || p.isSpectator())) return false;
        int leash = candidate instanceof Player ? PLAYER_LEASH : LEASH;
        return distanceSq(candidate.blockPosition(), pack.center) <= leash * leash
                && level.isPositionEntityTicking(candidate.blockPosition())
                && ThirstyTerrain.allowed(level, candidate.blockPosition());
    }

    void update(ServerLevel level, Pack pack) {
        long now = level.getGameTime();
        if (pack.updated == now) return;
        pack.updated = now;
        boolean scan = Math.floorMod(now + pack.id.hashCode(), SCAN) == 0;
        if (pack.round == null && !scan) return;
        List<ThirstyEntity> active = new ArrayList<>(pack.members.size());
        for (UUID id : pack.members) {
            if (level.getEntity(id) instanceof ThirstyEntity mob && mob.isAlive() && !mob.isNoAi()
                    && level.isPositionEntityTicking(mob.blockPosition()) && LoadedFaunaTerrain.canTick(level, mob)) {
                active.add(mob);
            }
        }
        // Player detection is independent of the wildlife cooldown and an existing
        // animal round. Once selected, keep that player until they leave the leash.
        LivingEntity current = prey(level, pack);
        boolean search = scan && !active.isEmpty() && LoadedFaunaTerrain.search(level);
        if (search && (!(current instanceof Player) || !available(level, pack, current))) {
            Player nearest = null;
            double best = PLAYER_DETECT * (double) PLAYER_DETECT + 1;
            for (Player player : level.players()) {
                if (!available(level, pack, player)) continue;
                for (ThirstyEntity mob : active) {
                    double distance = mob.distanceToSqr(player);
                    if (distance < best && mob.canSpot(player)) {
                        best = distance;
                        nearest = player;
                    }
                }
            }
            if (nearest != null) {
                // Cancel the old round, never retarget an already launched hit.
                pack.round = null;
                pack.callers = List.of();
                pack.prey = nearest.getUUID();
                pack.announcedPrey = null;
                pack.destination = null;
                pack.quietUntil = now;
                pack.migrateAt = now + NO_PREY;
                current = nearest;
                setDirty();
            }
        }
        if (pack.round != null) {
            LivingEntity target = prey(level, pack);
            Set<UUID> ids = new HashSet<>();
            for (ThirstyEntity mob : active) ids.add(mob.getUUID());
            if (!available(level, pack, target) || pack.round.complete(ids, now)) {
                pack.round = null;
                pack.callers = List.of();
                boolean ongoing = available(level, pack, target);
                pack.quietUntil = now + (ongoing ? ROUND_PAUSE : target instanceof Player ? PLAYER_PAUSE : PREY_PAUSE);
                if (!ongoing) {
                    pack.prey = null;
                    pack.announcedPrey = null;
                }
                setDirty();
            }
            return;
        }

        if (active.isEmpty() || !search) return;
        LivingEntity target = prey(level, pack);
        if (!available(level, pack, target)) {
            pack.prey = null;
            pack.announcedPrey = null;
            target = null;
        }
        if (now < pack.quietUntil || !active.stream().anyMatch(ThirstyEntity::huntReady)) return;
        ThirstyEntity scout = null;
        if (target instanceof Player) {
            // Only signal when a hunter has actually reached a tree and the
            // player is within striking distance. Until then all members stalk.
            for (ThirstyEntity mob : active) {
                if (mob.canAmbush(level, target)) {
                    scout = mob;
                    break;
                }
            }
            if (scout == null) return;
        } else if (available(level, pack, target)) {
            for (ThirstyEntity mob : active) {
                if (mob.canSpot(target)) {
                    scout = mob;
                    break;
                }
            }
        }
        if (scout == null) {
            pack.prey = null;
            pack.announcedPrey = null;
            // Query each member's local area so a scout on the edge can raise the alarm.
            double best = Double.MAX_VALUE;
            for (ThirstyEntity mob : active) {
                var found = level.getEntitiesOfClass(LivingEntity.class, mob.getBoundingBox().inflate(DETECT),
                        candidate -> !(candidate instanceof Player) && available(level, pack, candidate));
                found.sort(Comparator.comparingDouble(mob::distanceToSqr));
                int checked = 0;
                for (LivingEntity candidate : found) {
                    if (checked++ == 8) break;
                    double distance = mob.distanceToSqr(candidate);
                    if (distance >= best || !mob.canSpot(candidate)) continue;
                    target = candidate;
                    scout = mob;
                    best = distance;
                    break;
                }
            }
        }
        if (scout != null) {
            boolean newHunt = !target.getUUID().equals(pack.announcedPrey);
            pack.prey = target.getUUID();
            pack.announcedPrey = pack.prey;
            List<UUID> members = new ArrayList<>();
            members.add(scout.getUUID());
            for (ThirstyEntity mob : active) if (mob != scout) members.add(mob.getUUID());
            pack.alarmAt = now;
            pack.callers = newHunt ? members : List.of();
            long open = now + (newHunt ? ThirstyEntity.Clip.SCREAM.ticks + (members.size() - 1) * 4L : 0);
            pack.round = new Round(members, open);
            pack.migrateAt = now + NO_PREY;
            // Saving mid-hunt restarts the encounter only after a quiet period.
            pack.quietUntil = now + (target instanceof Player ? PLAYER_PAUSE : PREY_PAUSE);
            setDirty();
            return;
        }
        if (pack.natural) migrate(level, pack, active, now);
    }

    private void migrate(ServerLevel level, Pack pack, List<ThirstyEntity> active, long now) {
        if (pack.destination != null) {
            long arrived = active.stream().filter(mob -> distanceSq(mob.blockPosition(), pack.destination) < 10 * 10).count();
            if (arrived * 2 >= active.size() && separated(pack.destination, pack.id)) {
                unindex(pack);
                pack.center = pack.destination;
                index(pack);
            } else if (now < pack.migrateAt) return;
            pack.destination = null;
            pack.migrateAt = now + NO_PREY;
            setDirty();
            return;
        }
        if (pack.migrateAt == 0) {
            pack.migrateAt = now + NO_PREY;
            setDirty();
            return;
        }
        if (now < pack.migrateAt) return;
        pack.migrateAt = now + NO_PREY;
        ThirstyEntity leader = active.getFirst();
        BlockPos nearest = null;
        PaleDeerEntity nearestDeer = null;
        double best = MIGRATION_RANGE * MIGRATION_RANGE;
        // Entity lookup observes only live, loaded members of the existing deer population.
        for (PaleDeerEntity deer : level.getEntitiesOfClass(PaleDeerEntity.class,
                leader.getBoundingBox().inflate(MIGRATION_RANGE, 32, MIGRATION_RANGE), LivingEntity::isAlive)) {
            double distance = distanceSq(deer.blockPosition(), pack.center);
            if (distance < best && distance > 12 * 12 && ThirstyTerrain.allowed(level, deer.blockPosition())) {
                best = distance;
                nearest = deer.blockPosition();
                nearestDeer = deer;
            }
        }
        if (nearestDeer != null && nearestDeer.herdId() != null) {
            var herd = PaleDeerHerd.of(level).get(nearestDeer.herdId());
            if (herd != null && herd.target != null && distanceSq(herd.target, nearest) <= 24 * 24
                    && LoadedFaunaTerrain.chunk(level, herd.target) != null && ThirstyTerrain.allowed(level, herd.target)) {
                nearest = herd.target;
            }
        }
        double heading = nearest == null ? level.random.nextDouble() * Math.TAU
                : Math.atan2(nearest.getZ() - pack.center.getZ(), nearest.getX() - pack.center.getX());
        for (int i = 0; i < 9; i++) {
            double angle = heading + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 8;
            double step = Math.min(30, Math.sqrt(best));
            int x = pack.center.getX() + Mth.floor(Math.cos(angle) * step);
            int z = pack.center.getZ() + Mth.floor(Math.sin(angle) * step);
            BlockPos site = ThirstyTerrain.surface(level, x, z, false);
            if (site == null || !ThirstyTerrain.forest(level, site) || !separated(site, pack.id)) continue;
            pack.destination = site;
            pack.migrateAt = now + 520;
            break;
        }
        setDirty();
    }

    private static ThirstyPacks load(CompoundTag tag, HolderLookup.Provider registries) {
        ThirstyPacks data = new ThirstyPacks();
        ListTag saved = tag.getList("Packs", Tag.TAG_COMPOUND);
        for (int i = 0; i < saved.size(); i++) {
            CompoundTag entry = saved.getCompound(i);
            Pack pack = new Pack(entry.getUUID("Id"), BlockPos.of(entry.getLong("Center")), entry.getBoolean("Natural"));
            pack.quietUntil = entry.getLong("QuietUntil");
            pack.migrateAt = entry.getLong("MigrateAt");
            if (entry.contains("Destination")) pack.destination = BlockPos.of(entry.getLong("Destination"));
            for (Tag member : entry.getList("Members", Tag.TAG_INT_ARRAY)) pack.members.add(NbtUtils.loadUUID(member));
            if (pack.members.isEmpty()) continue;
            data.packs.put(pack.id, pack);
            data.index(pack);
        }
        return data;
    }

    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag saved = new ListTag();
        for (Pack pack : packs.values()) {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Id", pack.id);
            entry.putLong("Center", pack.center.asLong());
            entry.putBoolean("Natural", pack.natural);
            entry.putLong("QuietUntil", pack.quietUntil);
            entry.putLong("MigrateAt", pack.migrateAt);
            if (pack.destination != null) entry.putLong("Destination", pack.destination.asLong());
            ListTag members = new ListTag();
            for (UUID id : pack.members) members.add(NbtUtils.createUUID(id));
            entry.put("Members", members);
            saved.add(entry);
        }
        tag.put("Packs", saved);
        return tag;
    }
}
