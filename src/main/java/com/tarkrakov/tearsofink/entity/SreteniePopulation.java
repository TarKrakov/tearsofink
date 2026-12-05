package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.sound.ModSounds;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static com.tarkrakov.tearsofink.entity.SretenieRoads.*;

/** Exactly one logical resident per road. Only the roster is stored on disk. */
public final class SreteniePopulation extends SavedData {
    static final int RESPAWN_TICKS = 12_000;
    private static final int UPDATE_TICKS = 20;
    private static final SavedData.Factory<SreteniePopulation> FACTORY =
            new SavedData.Factory<>(SreteniePopulation::new, SreteniePopulation::load, null);
    private final Road[] roads = new Road[InkLandsLayout.ROADS];

    private SreteniePopulation() {
        for (int id = 0; id < roads.length; id++) roads[id] = new Road(id);
    }

    static SreteniePopulation of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(FACTORY, "toi_sretenie_population");
    }

    static void init() {
        SretenieGifts.init();
        SreteniePlacedLogs.init();
        SretenieCommands.init();
        ServerTickEvents.END_WORLD_TICK.register(SreteniePopulation::tick);
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            ServerLevel level = ModDimensions.lands(server);
            if (level == null) return;
            var population = of(level);
            for (Road road : population.roads) {
                if (road.body != null && road.body.isAlive()) population.snapshot(level, road.body);
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof SretenieEntity resident && resident.roadId() >= 0 && ModDimensions.isLands(level)) {
                of(level).unload(level, resident);
            }
        });
    }

    private static final class Road {
        final int id;
        double along = Double.NaN;
        double offset;
        int direction = -1;
        double elevation = 80;
        float health = SretenieEntity.HEALTH;
        long pauseUntil;
        long nextPause;
        long respawnAt;
        long sceneReady;
        long attackReady;
        long crossingUntil;
        Vec3 lastPosition;
        UUID lastBody;
        boolean hadBody;
        SretenieEntity body;
        long lastPlayerNear;
        int pathAttempts;

        Road(int id) { this.id = id; }

        void initialise(InkLandsLayout layout, long time, double maximum) {
            if (Double.isFinite(along)) return;
            RandomSource random = RandomSource.create(layout.seed() ^ (0x672b7165L * (id + 1)));
            along = maximum - 37 - random.nextInt(29);
            offset = (random.nextBoolean() ? 1 : -1) * (18 + random.nextInt(15));
            nextPause = time + 650 + random.nextInt(650);
        }

        Vec3 point(InkLandsLayout layout, double progress, double lateral) {
            return SretenieRoads.point(layout, id, progress, lateral, elevation);
        }

        void read(CompoundTag tag) {
            along = tag.contains("Along", Tag.TAG_ANY_NUMERIC) ? tag.getDouble("Along") : Double.NaN;
            offset = Math.clamp(tag.getDouble("Offset"), -38, 38);
            direction = tag.getInt("Direction") > 0 ? 1 : -1;
            elevation = tag.contains("Y", Tag.TAG_ANY_NUMERIC) ? tag.getDouble("Y") : 80;
            health = tag.contains("Health", Tag.TAG_ANY_NUMERIC)
                    ? Math.clamp(tag.getFloat("Health"), 1, SretenieEntity.HEALTH) : SretenieEntity.HEALTH;
            pauseUntil = tag.getLong("PauseUntil");
            nextPause = tag.getLong("NextPause");
            respawnAt = tag.getLong("RespawnAt");
            sceneReady = tag.getLong("SceneReady");
            attackReady = tag.getLong("AttackReady");
            crossingUntil = tag.getLong("CrossingUntil");
            if (tag.contains("ActualX", Tag.TAG_ANY_NUMERIC)) {
                lastPosition = new Vec3(tag.getDouble("ActualX"), elevation, tag.getDouble("ActualZ"));
            }
            if (tag.hasUUID("LastBody")) lastBody = tag.getUUID("LastBody");
            // A physical snapshot belongs to the old process. It rematerialises
            // from the saved terrain progress with the same HP and cooldowns.
            hadBody = false;
        }

        CompoundTag write() {
            CompoundTag tag = new CompoundTag();
            tag.putInt("Road", id);
            if (Double.isFinite(along)) tag.putDouble("Along", along);
            tag.putDouble("Offset", offset);
            tag.putInt("Direction", direction);
            tag.putDouble("Y", elevation);
            tag.putFloat("Health", health);
            tag.putLong("PauseUntil", pauseUntil);
            tag.putLong("NextPause", nextPause);
            tag.putLong("RespawnAt", respawnAt);
            tag.putLong("SceneReady", sceneReady);
            tag.putLong("AttackReady", attackReady);
            tag.putLong("CrossingUntil", crossingUntil);
            tag.putBoolean("HadBody", hadBody);
            if (lastPosition != null) {
                tag.putDouble("ActualX", lastPosition.x);
                tag.putDouble("ActualZ", lastPosition.z);
            }
            if (lastBody != null) tag.putUUID("LastBody", lastBody);
            return tag;
        }
    }

    static SreteniePopulation load(CompoundTag tag, HolderLookup.Provider registries) {
        var roster = new SreteniePopulation();
        boolean[] loaded = new boolean[roster.roads.length];
        ListTag list = tag.getList("Roads", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            var entry = list.getCompound(i);
            int id = entry.getInt("Road");
            if (id >= 0 && id < loaded.length && !loaded[id] && entry.contains("Road", Tag.TAG_INT)) {
                roster.roads[id].read(entry);
                loaded[id] = true;
            }
        }
        return roster;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Road road : roads) list.add(road.write());
        tag.putInt("Schema", 1);
        tag.put("Roads", list);
        return tag;
    }

    private static void tick(ServerLevel level) {
        if (!ModDimensions.isLands(level) || level.getGameTime() % UPDATE_TICKS != 0) return;
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout == null) return;
        SreteniePopulation population = of(level);
        for (Road road : population.roads) population.update(level, layout, road);
        population.setDirty();
    }

    private void update(ServerLevel level, InkLandsLayout layout, Road road) {
        long now = level.getGameTime();
        double maximum = outer(layout, road.id);
        road.initialise(layout, now, maximum);
        road.along = Mth.clamp(road.along, INNER, maximum);

        if (road.respawnAt != 0) {
            if (now < road.respawnAt) return;
            road.along = Mth.clamp(road.along + 65 * road.direction, INNER, maximum);
            road.respawnAt = 0;
            road.health = SretenieEntity.HEALTH;
            road.nextPause = now + 600;
            road.pauseUntil = 0;
            road.lastPosition = null;
        }
        SretenieEntity body = road.body;
        if (body != null && body.isRemoved()) {
            unload(level, body);
            body = road.body;
        }

        if (body == null) {
            Vec3 at = road.point(layout, road.along, desiredOffset(road, now));
            if (road.lastPosition != null) {
                materialise(level, layout, road, road.lastPosition, maximum);
                if (road.body != null) return;
            }
            if (now >= road.pauseUntil) {
                advanceVirtual(level, layout, road, maximum);
                at = road.point(layout, road.along, desiredOffset(road, now));
            }
            if (now >= road.nextPause) {
                schedulePause(level, road);
                playVirtualHowl(level, layout, at);
            }
            materialise(level, layout, road, at, maximum);
            return;
        }

        capture(layout, road, body);
        if (level.players().stream().anyMatch(player -> within(player, road.lastPosition, MATERIALISE_MAX))) {
            road.lastPlayerNear = now;
        } else if (now - road.lastPlayerNear >= 120
                && level.players().stream().noneMatch(p -> within(p, road.lastPosition, VANISH)
                        && visible(level, p, road.lastPosition))) {
            body.endUnobservedActions();
            capture(layout, road, body);
            road.body = null;
            road.hadBody = false;
            body.discard();
            return;
        }

        if (!body.freeToWander()) return;
        if (now >= road.nextPause && body.startHowl()) schedulePause(level, road);
        if (now < road.pauseUntil || !body.freeToWander() || !body.getNavigation().isDone()) return;
        if (road.along <= INNER + 1 || road.along >= maximum - 1) road.direction = road.along <= INNER + 1 ? 1 : -1;

        int pattern = road.pathAttempts++;
        for (int attempt = 0; attempt < 4; attempt++) {
            int variant = Math.floorMod(pattern + attempt, 8);
            double distance = variant < 2 ? 11 : variant < 5 ? 7 : 14;
            double progress = Mth.clamp(road.along + distance * road.direction, INNER, maximum);
            double current = lateral(layout, road.id, road.along, body.position());
            double preferred = desiredOffset(road, now);
            double lane = switch (variant) {
                case 0 -> preferred;
                case 1 -> Mth.clamp(current, -32, 32);
                case 2 -> preferred - Math.signum(preferred) * 7;
                case 3 -> preferred + Math.signum(preferred) * 7;
                case 4 -> Mth.clamp(current, -25, 25);
                case 5 -> Math.signum(preferred) * 9;
                case 6 -> -Math.signum(preferred) * 8;
                default -> 0;
            };
            Vec3 site = site(level, layout, road.point(layout, progress, lane), false);
            if (site == null || site.distanceToSqr(body.position()) < 4 || Math.abs(body.getY() - site.y) > 5) continue;
            if (body.navigate(level, site, .55)) {
                road.pathAttempts = 0;
                return;
            }
        }
        if (localDetour(level, layout, road, body, maximum, pattern)) return;
        if (road.pathAttempts >= 8) {
            road.direction *= -1;
            road.pathAttempts = 0;
        }
    }

    private static boolean localDetour(ServerLevel level, InkLandsLayout layout, Road road, SretenieEntity body,
                                       double maximum, int phase) {
        double advance = Mth.clamp(road.along + 12 * road.direction, INNER, maximum);
        Vec3 intent = road.point(layout, advance, desiredOffset(road, level.getGameTime()));
        double yaw = Math.atan2(intent.z - body.getZ(), intent.x - body.getX());
        for (int attempt = 0; attempt < 4; attempt++) {
            int side = (phase + attempt) % 2 == 0 ? 1 : -1;
            double angle = yaw + side * (.55 + .35 * (attempt / 2));
            double distance = attempt < 2 ? 6.5 : 4.5;
            Vec3 column = body.position().add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
            Vec3 site = site(level, layout, column, false);
            if (site == null || Math.abs(body.getY() - site.y) > 3.5) continue;
            if (body.navigate(level, site, .54)) return true;
        }
        return false;
    }

    private static double desiredOffset(Road road, long time) {
        return time < road.crossingUntil ? 0 : road.offset;
    }

    private static void advanceVirtual(ServerLevel level, InkLandsLayout layout, Road road, double maximum) {
        long now = level.getGameTime();
        if (now % 2400 == road.id * 20L && level.random.nextInt(4) == 0) {
            road.crossingUntil = now + 120 + level.random.nextInt(130);
            road.offset = -(Math.signum(road.offset)) * (15 + level.random.nextInt(21));
        }
        double next = road.along + .91 * road.direction;
        if (next < INNER || next > maximum) {
            road.direction *= -1;
            next = Mth.clamp(next, INNER, maximum);
        }
        Vec3 ideal = road.point(layout, next, desiredOffset(road, now));
        if (validRegion(level, layout, ideal)) {
            road.along = next;
            road.lastPosition = null;
            return;
        }
        // A lake, temple, boundary or gate can cover a road shoulder. Prefer a
        // small detour and keep virtual movement continuous along the road.
        for (double offset : new double[]{road.offset * .55, -road.offset, 0}) {
            if (validRegion(level, layout, road.point(layout, next, offset))) {
                if (offset != 0) road.offset = Math.copySign(Math.max(15, Math.abs(offset)), offset);
                else road.crossingUntil = now + 50;
                road.along = next;
                road.lastPosition = null;
                return;
            }
        }
        road.direction *= -1;
    }

    private static void schedulePause(ServerLevel level, Road road) {
        road.pauseUntil = level.getGameTime() + 120 + level.random.nextInt(241);
        road.nextPause = road.pauseUntil + 820 + level.random.nextInt(860);
    }

    private static void playVirtualHowl(ServerLevel level, InkLandsLayout layout, Vec3 point) {
        if (level.players().stream().noneMatch(player -> within(player, point, 112))) return;
        Vec3 at = site(level, layout, point, false);
        if (at != null) level.playSound(null, at.x, at.y + 2.7, at.z,
                ModSounds.SRETENIE_HOWL, SoundSource.NEUTRAL, .86f, 1);
    }

    private static void materialise(ServerLevel level, InkLandsLayout layout, Road road, Vec3 point, double maximum) {
        var players = level.players();
        if (players.stream().noneMatch(player -> within(player, point, MATERIALISE_MAX + 12))
                || !LoadedFaunaTerrain.search(level)) return;
        double preferred = desiredOffset(road, level.getGameTime());
        int shift = (int) ((level.getGameTime() / 20 + road.id * 3L) % 12);
        for (int attempt = 0; attempt < 16; attempt++) {
            Vec3 position;
            if (attempt == 0) {
                position = road.lastPosition == null ? point : road.lastPosition;
            } else {
                int variant = Math.floorMod(shift + attempt - 1, 24);
                double along = Mth.clamp(road.along + (variant / 4 - 2.5) * 6, INNER, maximum);
                double shoulder = switch (variant % 4) {
                    case 0 -> preferred + 9;
                    case 1 -> preferred - 9;
                    case 2 -> preferred + (shift % 3 - 1) * 2;
                    default -> preferred * .38;
                };
                if (attempt >= 14) shoulder = (attempt - 14) * Math.signum(preferred) * 4;
                position = road.point(layout, along, shoulder);
            }
            Vec3 at = site(level, layout, position, true);
            if (at == null || players.stream().noneMatch(p -> within(p, at, MATERIALISE_MAX)
                    && Math.abs(p.getY() - at.y) < 38)) continue;
            if (players.stream().anyMatch(p -> within(p, at, MATERIALISE_MIN)
                    || within(p, at, VANISH) && visible(level, p, at))) continue;
            SretenieEntity mob = ModMobs.SRETENIE.create(level);
            if (mob == null) return;
            mob.moveTo(at.x, at.y, at.z, yaw(layout, road.id, road.along, road.direction), 0);
            mob.bindRoad(road.id, road.health, road.sceneReady, road.attackReady);
            // Reserve before addFreshEntity. Server event callbacks and a second
            // observer in the same tick still see a single occupied road.
            road.body = mob;
            if (level.addFreshEntity(mob)) {
                road.lastPlayerNear = level.getGameTime();
                capture(layout, road, mob);
                return;
            }
            road.body = null;
        }
    }

    private static void capture(InkLandsLayout layout, Road road, SretenieEntity body) {
        road.along = projection(layout, road.id, body.position(), outer(layout, road.id));
        road.elevation = body.getY();
        road.lastPosition = body.position();
        road.lastBody = body.getUUID();
        road.hadBody = true;
        if (body.getHealth() > 0) road.health = body.getHealth();
        road.sceneReady = body.sceneReady();
        road.attackReady = body.attackReady();
    }

    void snapshot(ServerLevel level, SretenieEntity body) {
        Road road = roads[body.roadId()];
        if (road.body != body) return;
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout != null) {
            capture(layout, road, body);
            setDirty();
        }
    }

    private void unload(ServerLevel level, SretenieEntity body) {
        Road road = roads[body.roadId()];
        if (road.body != body) return;
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout != null) capture(layout, road, body);
        road.body = null;
        road.hadBody = false;
        setDirty();
    }

    void died(ServerLevel level, SretenieEntity body) {
        Road road = roads[body.roadId()];
        if (road.body != body || road.respawnAt != 0) return;
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout != null) capture(layout, road, body);
        road.respawnAt = level.getGameTime() + RESPAWN_TICKS;
        road.body = null;
        road.hadBody = false;
        setDirty();
    }

    public SretenieEntity loaded(int id) {
        if (id < 0 || id >= roads.length) return null;
        SretenieEntity body = roads[id].body;
        return body != null && body.isAlive() && !body.isRemoved() ? body : null;
    }

    public List<String> status(ServerLevel level) {
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (layout == null) return List.of();
        long now = level.getGameTime();
        List<String> rows = new ArrayList<>();
        for (Road road : roads) {
            road.initialise(layout, now, outer(layout, road.id));
            Vec3 at = road.lastPosition != null ? road.lastPosition : road.point(layout, road.along, desiredOffset(road, now));
            String state = road.body != null ? road.body.clip().name()
                    : road.respawnAt > now ? "RESPAWN" : road.pauseUntil > now ? "VIRTUAL_REST" : "VIRTUAL";
            rows.add(String.format(Locale.ROOT,
                    "%d %s x=%.1f y=%.1f z=%.1f along=%.1f offset=%.1f direction=%+d hp=%.1f respawn_ticks=%d",
                    road.id, state, at.x, at.y, at.z, road.along, road.offset, road.direction,
                    road.health, Math.max(0, road.respawnAt - now)));
        }
        setDirty();
        return rows;
    }
}
