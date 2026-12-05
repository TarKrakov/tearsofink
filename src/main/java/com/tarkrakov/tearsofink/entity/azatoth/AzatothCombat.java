package com.tarkrakov.tearsofink.entity.azatoth;

import static com.tarkrakov.tearsofink.entity.azatoth.AzatothTuning.*;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.pantheon.PantheonMode;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class AzatothCombat {
    enum Move {
        PROJECTILE("cast_projectile", 70, 38), VOID("cast_void", 68, 43),
        REPULSE("cast_repulse", FIRST_REPULSE_TICKS, 68), TELEPORT("teleport", FIRST_TELEPORT_TICKS, 37),
        TELEPORT_FAR("teleport", FIRST_TELEPORT_TICKS, 37), TELEPORT_CLOSE("teleport", FIRST_TELEPORT_TICKS, 37),
        BEAM("beam_start", 104, 57), DASH("dash", FIRST_DASH_TICKS, 63),
        COLUMNS("cast_void", COLUMN_COOLDOWN, COLUMN_COOLDOWN), GIGA("teleport", 640, 640);

        final String clip;
        final int firstCooldown, secondCooldown;

        Move(String clip, int firstCooldown, int secondCooldown) {
            this.clip = clip;
            this.firstCooldown = firstCooldown;
            this.secondCooldown = secondCooldown;
        }

        int cooldown(PantheonMode mode, boolean second, boolean air) {
            int base = second ? secondCooldown : firstCooldown;
            if (air) return this == PROJECTILE ? 42 : base;
            return mode.techniqueCooldown(base, groundFloor(second));
        }

        private int groundFloor(boolean second) {
            return switch (this) {
                case PROJECTILE -> second ? 32 : 60;
                case VOID -> second ? 37 : 58;
                case REPULSE -> second ? 58 : 136;
                case TELEPORT, TELEPORT_FAR, TELEPORT_CLOSE -> second ? 31 : 85;
                case BEAM -> second ? 48 : 88;
                case DASH -> second ? 54 : 136;
                case COLUMNS, GIGA -> second ? secondCooldown : firstCooldown;
            };
        }

        Move cooldownKey() { return clip.equals("teleport") && this != GIGA ? TELEPORT : this; }
    }

    private enum Pattern {
        WITHDRAW(Move.TELEPORT_FAR, Move.VOID, Move.BEAM),
        PRESSURE(Move.TELEPORT_CLOSE, Move.REPULSE, Move.BEAM),
        FLANK(Move.PROJECTILE, Move.TELEPORT, Move.BEAM),
        PIN(Move.VOID, Move.PROJECTILE, Move.REPULSE);

        final Move[] moves;

        Pattern(Move... moves) { this.moves = moves; }
    }

    private record Plan(Move move, Vec3 point) {}
    private record Zone(Vec3 at, Vec3 hand, int start) {}
    private record Column(UUID target, Vec3 previous, Vec3 at, Vec3 end) {}
    private record Flash(String texture, Vec3 at, Vec3 normal, float size, int start, int duration) {}
    private static final class Orb {
        final UUID target;
        final int id, start;
        Vec3 at, previous, velocity;

        Orb(UUID target, int id, int start, Vec3 at, Vec3 velocity) {
            this.target = target;
            this.id = id;
            this.start = start;
            this.at = this.previous = at;
            this.velocity = velocity;
        }
    }

    private final AzatothEntity boss;
    private final AzatothGigaBeam giga;
    private final Map<Move, Integer> ready = new EnumMap<>(Move.class);
    private final Map<UUID, Integer> lastBeamContact = new HashMap<>();
    private final List<Orb> orbs = new ArrayList<>();
    private final List<Zone> zones = new ArrayList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private final List<Column> columns = new ArrayList<>();
    private Pattern pattern, previousPattern;
    private Move previousMove;
    private Plan active;
    private ServerPlayer repulseTarget, patternTarget;
    private int next, chain, continuationEnds, attempts, hits, orbId, lastOrbImpact, nextAirZones, columnsStart;
    private boolean beamAborted;
    private Vec3 dashFrom, aim, beamFrom, beamTo;
    private String decision = "idle";

    AzatothCombat(AzatothEntity boss) {
        this.boss = boss;
        giga = new AzatothGigaBeam(boss, this);
    }

    static List<String> diagnostics() {
        return List.of("projectile", "void", "repulse", "teleport", "beam", "dash", "columns", "giga");
    }

    boolean diagnose(String name, ServerPlayer target, List<ServerPlayer> players) {
        for (Move move : Move.values()) {
            if (!move.name().equalsIgnoreCase(name)) continue;
            Plan plan = plan(move, target, players, false);
            if (plan == null) return false;
            chain = 0;
            clearPattern();
            start(plan, target, "operator");
            return true;
        }
        return false;
    }

    String status() {
        return decision + " / chain=" + chain + " / orb=" + orbs.size() + " / zone=" + zones.size()
                + " / columns=" + columns.size() + " / hits=" + hits + "/" + attempts + " / pause=" + Math.max(0, next - boss.tickCount)
                + " / pos=" + boss.blockPosition().toShortString();
    }

    void recover(int ticks) { next = boss.tickCount + ticks; }
    void beginSecond() {
        ready.clear();
        ready.put(Move.GIGA, boss.tickCount + 200);
        recover(6);
    }

    boolean holdsPosition() {
        return active != null && switch (active.move) {
            case BEAM, DASH, TELEPORT, TELEPORT_CLOSE, TELEPORT_FAR, GIGA -> true;
            case REPULSE -> boss.seconds() < FLICK;
            default -> false;
        };
    }
    boolean mayApproach() { return active != null || pattern == null && boss.tickCount >= next; }
    boolean mayTurn() {
        if (active == null) return true;
        return switch (active.move) {
            case BEAM -> boss.seconds() < 1.65f && aim == null;
            case REPULSE, DASH, TELEPORT, TELEPORT_CLOSE, TELEPORT_FAR, GIGA -> false;
            default -> true;
        };
    }

    void clear() {
        active = null;
        beamFrom = beamTo = aim = null;
        orbs.clear();
        zones.clear();
        columns.clear();
        flashes.clear();
        giga.clear();
        lastBeamContact.clear();
        ready.clear();
        clearPattern();
        previousPattern = null;
        previousMove = null;
        repulseTarget = null;
        nextAirZones = chain = 0;
    }

    void tickAscent(List<ServerPlayer> players) {
        tickZones(players);
        if (boss.hazardsAllowed()) airZones(players);
        expireFlashes();
    }

    void tick(List<ServerPlayer> players, ServerPlayer target, String clip, float before, float time) {
        if (!boss.attacksAllowed()) return;
        tickOrbs(players);
        if (!boss.attacksAllowed()) return;
        tickZones(players);
        if (!boss.attacksAllowed()) return;
        tickColumns(players);
        if (!boss.attacksAllowed()) return;
        if (boss.air()) airZones(players);
        expireFlashes();
        if (patternTarget != null && !players.contains(patternTarget)) clearPattern();

        if (!boss.air() && (active == null || active.move != Move.REPULSE && active.move != Move.GIGA)
                && reactToClosePlayer(players)) return;
        if (active != null) {
            run(players, target, clip, before, time);
            return;
        }
        if (target == null || boss.tickCount < next) return;
        if (boss.second()) {
            if (pattern != null && continuePattern(target, players)) return;
            Plan special = plan(Move.GIGA, target, players, true);
            if (special != null) {
                chain = 0;
                start(special, target, "staff ritual");
                return;
            }
            if (choosePattern(target, players)) return;
        }
        chooseSingle(target, players);
    }

    private boolean reactToClosePlayer(List<ServerPlayer> players) {
        if (!ready(Move.REPULSE)) return false;
        boolean arrived = active != null && active.move == Move.TELEPORT_CLOSE
                && boss.seconds() >= SNAP && horizontal(active.point, boss.position()) < .3;
        boolean planned = (active == null || arrived) && pattern != null && chain < pattern.moves.length
                && pattern.moves[chain] == Move.REPULSE;
        if (pattern != null) {
            if (!planned || !repulseTargetInRange(patternTarget)) return false;
            start(new Plan(Move.REPULSE, null), patternTarget, pattern.name());
            return true;
        }
        ServerPlayer closest = null;
        double nearest = REPULSE_RADIUS + .01;
        for (ServerPlayer player : players) {
            double distance = horizontal(player.position(), boss.position());
            if (distance < nearest && repulseTargetInRange(player)) {
                closest = player;
                nearest = distance;
            }
        }
        if (closest == null) return false;
        chain = 0;
        if (active != null && active.move == Move.BEAM) boss.sound("beam_end", staff(boss.seconds()));
        start(new Plan(Move.REPULSE, null), closest, "close response");
        return true;
    }

    ServerPlayer patternTarget() { return patternTarget; }

    private void clearPattern() {
        pattern = null;
        patternTarget = null;
    }

    private boolean continuePattern(ServerPlayer target, List<ServerPlayer> players) {
        Plan follow = plan(pattern.moves[chain], target, players, true);
        if (follow != null) {
            start(follow, target, pattern.name());
            return true;
        }
        if (boss.tickCount < continuationEnds) {
            recover(2);
            return true;
        }
        clearPattern();
        return false;
    }

    private boolean choosePattern(ServerPlayer target, List<ServerPlayer> players) {
        double distance = horizontal(target.position(), boss.position());
        double best = Double.NEGATIVE_INFINITY;
        Plan selected = null;
        for (Pattern candidate : Pattern.values()) {
            if (candidate == previousPattern || !ready(candidate.moves[1]) || !ready(candidate.moves[2])) continue;
            Plan start = plan(candidate.moves[0], target, players, true);
            if (start == null) continue;
            double score = switch (candidate) {
                case WITHDRAW -> distance < 13 ? 9 : 6;
                case PRESSURE -> distance > REPULSE_RADIUS ? 10 : 4;
                case FLANK -> distance > 12 ? 9 : 7;
                case PIN -> distance < 15 ? 8 : 5;
            };
            score += boss.getRandom().nextDouble() * 4;
            if (score > best) {
                best = score;
                selected = start;
                pattern = candidate;
            }
        }
        if (selected == null) return false;
        previousPattern = pattern;
        patternTarget = target;
        chain = 0;
        start(selected, target, pattern.name());
        return true;
    }

    private void chooseSingle(ServerPlayer target, List<ServerPlayer> players) {
        Plan choice = null;
        double best = Double.NEGATIVE_INFINITY;
        double distance = horizontal(target.position(), boss.position());
        for (Move move : Move.values()) {
            if (move == Move.GIGA || move == Move.TELEPORT_CLOSE || move == Move.TELEPORT_FAR) continue;
            Plan plan = plan(move, target, players, true);
            if (plan == null) continue;
            double score = switch (move) {
                case PROJECTILE -> boss.air() ? 18 : 9;
                case VOID -> boss.air() ? 5 : 8;
                case REPULSE -> 13;
                case TELEPORT -> distance > 15 || distance < 9 ? 15 : 12;
                case BEAM -> distance > 10 ? 10 : 6;
                case DASH -> distance > 10 || distance < 4.5 ? 16 : 8;
                case COLUMNS -> 22;
                default -> throw new IllegalStateException("Not a standalone attack: " + move);
            };
            int repetition = boss.air() && move == Move.PROJECTILE ? 3 : 7;
            score += boss.getRandom().nextDouble() * 2 - (move == previousMove ? repetition : 0);
            if (score > best) { choice = plan; best = score; }
        }
        if (choice == null) {
            decision = "holding: range, line of sight, cooldown or escape";
            recover(3);
            return;
        }
        chain = 0;
        start(choice, target, "opener");
    }

    private boolean ready(Move move) {
        return boss.tickCount >= ready.getOrDefault(move.cooldownKey(), 0);
    }

    private boolean repulseTargetInRange(ServerPlayer target) {
        return horizontal(target.position(), boss.position()) <= REPULSE_RADIUS
                && target.getY() < FLOOR + 2.4 && boss.hasLineOfSight(target);
    }

    private Plan plan(Move move, ServerPlayer target, List<ServerPlayer> players, boolean cooldown) {
        if (cooldown && !ready(move)) return null;
        double distance = horizontal(target.position(), boss.position());
        boolean visible = boss.hasLineOfSight(target);
        Vec3 position = boss.position();
        return switch (move) {
            case PROJECTILE -> visible && distance < RANGE - 2 && orbs.size() <= orbLimit() - 2 ? new Plan(move, null) : null;
            case VOID -> {
                if (!visible || distance > 24 || zones.size() >= zoneLimit()) yield null;
                Vec3 velocity = target.getDeltaMovement().multiply(1, 0, 1);
                if (velocity.length() > .15) velocity = velocity.normalize().scale(.15);
                Vec3 p = target.position().add(velocity.scale(7)).with(Direction.Axis.Y, FLOOR);
                yield flatArea(p, ZONE_RADIUS) && escapes(players, p, null, null, BEAM_RADIUS) ? new Plan(move, p) : null;
            }
            case REPULSE -> !boss.air() && repulseTargetInRange(target) ? new Plan(move, null) : null;
            case TELEPORT, TELEPORT_FAR, TELEPORT_CLOSE -> {
                Vec3 at = boss.air() ? null : teleportSite(target, players, move);
                yield at == null ? null : new Plan(move, at);
            }
            case BEAM -> {
                if (!visible || distance < 3 || distance > RANGE - 2) yield null;
                Vec3 from = boss.pose(0).staff(position, boss.getYRot());
                yield escapes(players, null, from, beamEnd(from, feetAim(target), RANGE), BEAM_RADIUS)
                        ? new Plan(move, null) : null;
            }
            case DASH -> {
                if (boss.air() || distance > 25 || distance >= 5 && distance < 8) yield null;
                Vec3 direction = target.position().subtract(position).multiply(1, 0, 1).normalize();
                if (direction.lengthSqr() < .01) direction = boss.forward();
                if (distance < 5) direction = direction.reverse();
                Vec3 destination = null;
                for (float angle : new float[]{0, .6f, -.6f}) {
                    Vec3 at = position.add(direction.yRot(angle).scale(DASH_DISTANCE));
                    if (safeArrival(at, players) && boss.clearTravel(position, at)) { destination = at; break; }
                }
                yield destination == null ? null : new Plan(move, destination);
            }
            case COLUMNS -> boss.air() && columns.isEmpty() ? new Plan(move, null) : null;
            case GIGA -> {
                Vec3 corner = boss.second() ? giga.chooseCorner(players) : null;
                yield corner == null ? null : new Plan(move, corner);
            }
        };
    }

    private Vec3 teleportSite(ServerPlayer target, List<ServerPlayer> players, Move move) {
        Vec3 back = boss.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        if (back.lengthSqr() < .01) back = boss.forward();
        double[] ranges = switch (move) {
            case TELEPORT_FAR -> new double[]{17, 15, 13};
            case TELEPORT_CLOSE -> new double[]{6, 7.5};
            default -> boss.second() ? new double[]{11.5, 13.5} : new double[]{8, 11};
        };
        Vec3 best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int angle : new int[]{65, -65, 110, -110, 150, -150, 25, -25}) {
            for (double range : ranges) {
                Vec3 at = target.position().add(back.yRot(angle * Mth.DEG_TO_RAD).scale(range))
                        .with(Direction.Axis.Y, FLOOR + LOW_HEIGHT);
                if (at.distanceTo(boss.position()) < 4 || !safeArrival(at, players)) continue;
                if (!visible(at.add(0, 2.1, 0), target.getEyePosition())) continue;
                double score = 9 - Math.abs(ranges[0] - range) - .07 * at.distanceTo(boss.position())
                        + boss.getRandom().nextDouble() * .8;
                if (score > bestScore) { best = at; bestScore = score; }
            }
        }
        return best;
    }

    boolean safeArrival(Vec3 at, List<ServerPlayer> players) {
        return boss.canStand(at) && !inZone(at, .9) && players.stream().noneMatch(p -> horizontal(p.position(), at) < 3)
                && flatArea(at, 1.4);
    }

    private void start(Plan plan, ServerPlayer target, String why) {
        active = plan;
        Move move = plan.move;
        previousMove = move;
        chain++;
        decision = why + " / " + move.name().toLowerCase(Locale.ROOT) + " vs " + target.getScoreboardName();
        int cooldown = move.cooldown(PantheonCombat.modeFor(boss), boss.second(), boss.air());
        ready.put(move.cooldownKey(), boss.tickCount + cooldown);
        repulseTarget = move == Move.REPULSE ? target : null;
        boss.turn(target.position(), move == Move.REPULSE ? 180 : 40);
        boss.play(move.clip, move == Move.GIGA ? 1 : castRate());
        aim = beamFrom = beamTo = null;
        beamAborted = false;
        Vec3 at = boss.position();
        switch (move) {
            case PROJECTILE -> boss.sound("orb_form", boss.pose(0).hand(at, boss.getYRot()));
            case REPULSE -> boss.sound("repulse_ready", at);
            case TELEPORT, TELEPORT_CLOSE, TELEPORT_FAR -> openTeleport(plan.point);
            case BEAM -> boss.sound("beam_charge", boss.pose(0).staff(at, boss.getYRot()));
            case DASH -> { dashFrom = at; boss.sound("dash", at); }
            case GIGA -> giga.start(plan.point);
            default -> {}
        }
        TearsOfInk.LOGGER.debug("Azatoth {} {}", boss.getUUID(), boss.combatStatus());
    }

    private float castRate() { return boss.second() ? 1.52f : boss.air() ? 1.48f : 1.28f; }

    void openTeleport(Vec3 to) {
        boss.sound("teleport_open", boss.position());
        boss.sound("teleport_open", to);
    }

    void teleport(Vec3 at) {
        Vec3 from = boss.position();
        boss.sound("teleport_snap", hand(SNAP));
        flash("teleport_burst", from.add(0, 1.2, 0), Vec3.ZERO, 3.8f, 13);
        boss.snap(at);
        flash("teleport_burst", at.add(0, 1.2, 0), Vec3.ZERO, 3.8f, 13);
        boss.sound("teleport_fold", from);
        boss.sound("teleport_fold", at);
    }

    private void run(List<ServerPlayer> players, ServerPlayer target, String clip, float before, float time) {
        float end = AzatothPose.length(clip);
        switch (active.move) {
            case PROJECTILE -> {
                end = 3.18f;
                if (target != null) for (float mark : ORB_MARKS) {
                    if (crossed(before, time, mark)) releaseOrbs(target, mark);
                    if (crossed(before, time, mark - .30f) && mark > 1) boss.sound("orb_form", hand(time));
                }
            }
            case VOID -> {
                end = 1.94f;
                if (crossed(before, time, VOID)) addZone(players, active.point, hand(VOID));
            }
            case REPULSE -> {
                end = 1.74f;
                if (time < .78f && players.contains(repulseTarget)) boss.turn(repulseTarget.position(), 30);
                if (crossed(before, time, FLICK)) repulse(players);
            }
            case TELEPORT, TELEPORT_CLOSE, TELEPORT_FAR -> {
                if (crossed(before, time, SNAP) && target != null && safeArrival(active.point, players)) {
                    boolean closeEnough = active.move != Move.TELEPORT_CLOSE
                            || horizontal(target.position(), active.point) <= REPULSE_RADIUS;
                    if (closeEnough) {
                        teleport(active.point);
                        boss.turn(target.position(), 180);
                    }
                }
            }
            case DASH -> {
                if (dashFrom != null && !boss.moveSafely(dashFrom.lerp(active.point, AzatothPose.smooth(time))))
                    dashFrom = null;
            }
            case BEAM -> {
                if (runBeam(players, target, clip, before, time)) return;
                end = .92f;
            }
            case COLUMNS -> {
                end = 1.94f;
                if (crossed(before, time, VOID)) startColumns(players);
            }
            case GIGA -> {
                if (giga.tick(players)) finish();
                return;
            }
        }
        if (boss.attacksAllowed() && time >= end) finish();
    }

    private void finish() {
        active = null;
        beamFrom = beamTo = aim = null;
        repulseTarget = null;
        boss.play("");
        if (pattern != null && chain < pattern.moves.length) {
            recover(3);
            continuationEnds = boss.tickCount + 15;
        } else {
            clearPattern();
            recover(boss.second() ? 8 + boss.getRandom().nextInt(4) : boss.air() ? 4 : 7 + boss.getRandom().nextInt(4));
        }
    }

    private void expireFlashes() {
        flashes.removeIf(flash -> boss.tickCount - flash.start >= flash.duration);
    }

    private Vec3 hand(float time) { return boss.pose(time).hand(boss.position(), boss.getYRot()); }
    private Vec3 staff(float time) { return boss.pose(time).staff(boss.position(), boss.getYRot()); }

    private void releaseOrbs(ServerPlayer target, float mark) {
        Vec3 at = hand(mark);
        Vec3 direction = target.position().add(0, .95, 0).subtract(at).normalize();
        // Keep all three authored release events; the middle airborne volley is a single orb.
        float[] splits = boss.air() && mark == ORB_MARKS[1] ? new float[]{0f} : new float[]{-.145f, .145f};
        for (float split : splits) {
            if (orbs.size() >= orbLimit()) break;
            Vec3 velocity = direction.yRot(split).scale(ORB_SPEED);
            orbs.add(new Orb(target.getUUID(), ++orbId, boss.tickCount, at, velocity));
        }
        boss.sound("orb_release", at);
    }

    private int orbLimit() { return boss.air() ? (boss.group() == 1 ? 9 : 13) : boss.group() == 1 ? 8 : 12; }

    private int zoneLimit() {
        return boss.airPressure() ? 4 + AzatothTuning.columns(boss.group()) : boss.second() ? 4 : boss.group() == 1 ? 2 : 3;
    }

    private boolean addZone(List<ServerPlayer> players, Vec3 at, Vec3 source) {
        if (zones.size() >= zoneLimit() || !flatArea(at, ZONE_RADIUS) || !escapes(players, at, null, null, BEAM_RADIUS))
            return false;
        zones.add(new Zone(at, source, boss.tickCount));
        boss.sound("zone_form", at);
        return true;
    }

    private void airZones(List<ServerPlayer> players) {
        if (players.isEmpty() || boss.tickCount < nextAirZones) return;
        nextAirZones = boss.tickCount + 32;
        int remaining = Math.min(4, players.size() + 1);
        float heading = boss.getRandom().nextFloat() * Mth.TWO_PI;
        Vec3 source = boss.position().add(0, 3.4, 0);
        for (int i = 0; i < 12 && remaining > 0 && zones.size() < zoneLimit(); i++) {
            ServerPlayer player = players.get(i % players.size());
            Vec3 offset = i == 0 ? player.getDeltaMovement().multiply(4, 0, 4) :
                    new Vec3(4.5 + (i % 3) * .8, 0, 0).yRot(heading + i * 1.94f);
            Vec3 at = player.position().add(offset).with(Direction.Axis.Y, FLOOR);
            if (!inZone(at, .8) && addZone(players, at, source)) remaining--;
        }
    }

    private void startColumns(List<ServerPlayer> players) {
        columnsStart = boss.tickCount;
        int count = AzatothTuning.columns(players.size());
        for (int i = 0; i < count; i++) {
            ServerPlayer player = players.get(i);
            Vec3 at = player.position().with(Direction.Axis.Y, SKY_HEIGHT);
            Vec3 end = clip(at, at.with(Direction.Axis.Y, FLOOR - 1));
            columns.add(new Column(player.getUUID(), at, at, end));
            boss.sound("beam_charge", end);
        }
    }

    private void tickColumns(List<ServerPlayer> players) {
        if (columns.isEmpty()) return;
        int age = boss.tickCount - columnsStart;
        if (age >= COLUMN_WARNING + COLUMN_DURATION) {
            boss.sound("beam_end", boss.position());
            columns.clear();
            return;
        }
        for (int i = columns.size() - 1; i >= 0; i--) {
            Column column = columns.get(i);
            ServerPlayer target = players.stream().filter(p -> p.getUUID().equals(column.target)).findFirst().orElse(null);
            if (target == null) {
                columns.remove(i);
                continue;
            }
            Vec3 at = columnStep(column.at, target.position());
            Vec3 end = clip(at, at.with(Direction.Axis.Y, FLOOR - 1));
            columns.set(i, new Column(column.target, column.at, at, end));
            if (age == COLUMN_WARNING) boss.sound("beam_release", end);
            if (age >= COLUMN_WARNING && (age - COLUMN_WARNING) % BEAM_CONTACT_TICKS == 0) {
                beamDamage(players, at, end, COLUMN_RADIUS, COLUMN_DAMAGE);
                if (!boss.attacksAllowed()) return;
            }
        }
    }

    private void tickOrbs(List<ServerPlayer> players) {
        for (Iterator<Orb> iterator = orbs.iterator(); iterator.hasNext();) {
            Orb orb = iterator.next();
            int age = boss.tickCount - orb.start;
            orb.previous = orb.at;
            if (age >= 5 && age <= 20) {
                for (ServerPlayer player : players) if (orb.target.equals(player.getUUID())) {
                    Vec3 to = player.position().add(0, .95, 0).subtract(orb.at).normalize();
                    Vec3 heading = orb.velocity.normalize();
                    if (heading.dot(to) > .3) orb.velocity = heading.lerp(to, .028).normalize().scale(ORB_SPEED);
                    break;
                }
            }
            Vec3 intended = orb.at.add(orb.velocity);
            var barrier = blockRay(orb.at, intended);
            Vec3 end = barrier.getLocation();
            boolean contact = barrier.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
            ServerPlayer victim = null;
            for (ServerPlayer player : players) {
                var hit = player.getBoundingBox().inflate(.20).clip(orb.at, end);
                if (hit.isPresent() || player.getBoundingBox().inflate(.20).contains(orb.at)) {
                    end = hit.orElse(orb.at);
                    victim = player;
                    contact = true;
                }
            }
            if (victim != null) {
                damage(victim, orb.at.subtract(orb.velocity.scale(2)), ORB_DAMAGE);
                // A lethal contact can end the trial and clear the hazards inside hurt().
                if (!boss.attacksAllowed()) return;
            }
            orb.at = end;
            if (age == 8 && orb.id % 2 == 0) boss.sound("orb_flight", end);
            if (contact || age >= (int) (RANGE / ORB_SPEED)) {
                if (boss.tickCount >= lastOrbImpact) {
                    boss.sound("orb_impact", end);
                    lastOrbImpact = boss.tickCount + 3;
                }
                flash("ink_impact", end, Vec3.ZERO, 1.3f, 10);
                iterator.remove();
            }
        }
    }

    private void tickZones(List<ServerPlayer> players) {
        for (Iterator<Zone> iterator = zones.iterator(); iterator.hasNext();) {
            Zone zone = iterator.next();
            int age = boss.tickCount - zone.start;
            for (int pulse : ZONE_PULSES) {
                if (age == pulse - 5) boss.sound("zone_warn", zone.at);
                if (age != pulse) continue;
                boss.sound("zone_pulse", zone.at);
                flash("ink_impact", zone.at.add(0, .85, 0), Vec3.ZERO, 3.6f, 9);
                for (ServerPlayer player : players) {
                    if (horizontal(player.position(), zone.at) <= ZONE_RADIUS
                            && player.getY() >= zone.at.y - .25 && player.getY() <= zone.at.y + 1.8
                            && visible(zone.at.add(0, .35, 0), player.position().add(0, .55, 0))) {
                        damage(player, player.position().add(0, -.5, 0), ZONE_DAMAGE);
                        if (!boss.hazardsAllowed()) return;
                    }
                }
            }
            if (age >= ZONE_TICKS) {
                boss.sound("zone_fade", zone.at);
                iterator.remove();
            }
        }
    }

    private void repulse(List<ServerPlayer> players) {
        Vec3 hand = hand(FLICK);
        Vec3 forward = boss.forward();
        boss.sound("repulse_flick", hand);
        boss.sound("repulse_wave", boss.position().add(forward.scale(2)));
        flash("repulse_wave", boss.position().add(forward.scale(3.2)).add(0, 1.3, 0), forward, 10, 12);
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(boss.position()).multiply(1, 0, 1);
            if (offset.length() > REPULSE_RADIUS || offset.normalize().dot(forward) < REPULSE_DOT
                    || Math.abs(player.getY() - boss.getY()) > 2.3 || !visible(hand, player.getEyePosition())) continue;
            Vec3 push = offset.normalize();
            Vec3 landing = player.position().add(push.scale(3.6 * REPULSE_PUSH_SCALE));
            boolean safe = flatArea(landing, .55) && !inZone(landing, .8)
                    && walkable(player, player.position(), landing);
            boolean hit = damage(player, boss.position(), REPULSE_DAMAGE);
            if (!boss.attacksAllowed()) return;
            if (hit && safe && player.isAlive()) {
                player.push(push.x * .82 * REPULSE_PUSH_SCALE, .22 * REPULSE_PUSH_SCALE,
                        push.z * .82 * REPULSE_PUSH_SCALE);
                player.hurtMarked = true;
            }
        }
    }

    private Vec3 feetAim(ServerPlayer target) {
        return target.position().add(0, boss.air() ? .48 : .8, 0);
    }

    private boolean runBeam(List<ServerPlayer> players, ServerPlayer target, String clip, float before, float time) {
        if (clip.equals("beam_start")) {
            Vec3 from = staff(time);
            Vec3 toward = target == null ? from.add(boss.forward().scale(RANGE)) : feetAim(target);
            if (crossed(before, time, 1.65f)) {
                Vec3 release = boss.pose(BEAM).staff(boss.position(), boss.getYRot());
                aim = toward.subtract(release).normalize();
                beamAborted = target == null || !escapes(players, null, release, beamEnd(release, toward, RANGE), BEAM_RADIUS);
            }
            if (aim != null && !beamAborted) setBeam(from);
            if (crossed(before, time, BEAM)) {
                if (beamAborted || aim == null) {
                    beamFrom = beamTo = null;
                    boss.play("beam_end", castRate());
                    boss.sound("beam_end", from);
                } else {
                    boss.play("beam_loop");
                    resetBeamContacts();
                    boss.sound("beam_release", from);
                    beamDamage(players, beamFrom, beamTo, BEAM_RADIUS, BEAM_DAMAGE);
                }
                return true;
            }
            return true;
        }
        if (clip.equals("beam_loop")) {
            if (time >= BEAM_TICKS / 20f) {
                boss.play("beam_end", castRate());
                boss.sound("beam_end", beamFrom);
                return true;
            }
            setBeam(staff(time));
            beamDamage(players, beamFrom, beamTo, BEAM_RADIUS, BEAM_DAMAGE);
            return true;
        }
        return false;
    }

    private void setBeam(Vec3 from) {
        beamFrom = from;
        beamTo = clip(from, from.add(aim.scale(RANGE)));
    }

    void resetBeamContacts() { lastBeamContact.clear(); }

    Vec3 beamEnd(Vec3 from, Vec3 toward, double range) {
        return clip(from, from.add(toward.subtract(from).normalize().scale(range)));
    }

    void beamDamage(List<ServerPlayer> players, Vec3 from, Vec3 to, double radius, float damageAmount) {
        for (ServerPlayer player : players) {
            if (boss.tickCount < lastBeamContact.getOrDefault(player.getUUID(), 0)) continue;
            Vec3 middle = player.getBoundingBox().getCenter();
            Vec3 nearest = nearest(from, to, middle);
            // Check the player's vertical capsule, including crouched model heights.
            double y = Mth.clamp(nearest.y, player.getBoundingBox().minY + .2, player.getBoundingBox().maxY - .15);
            Vec3 body = new Vec3(middle.x, y, middle.z);
            nearest = nearest(from, to, body);
            if (nearest.distanceToSqr(body) > Mth.square(radius + .26)
                    || !visible(nearest, body)) continue;
            lastBeamContact.put(player.getUUID(), boss.tickCount + BEAM_CONTACT_TICKS);
            damage(player, from, damageAmount);
            if (!boss.attacksAllowed()) return;
        }
    }

    private boolean damage(ServerPlayer player, Vec3 source, float amount) {
        if (!player.isAlive() || !boss.hazardsAllowed()) return false;
        DamageSource attack = new DamageSource(boss.damageSources().mobAttack(boss).typeHolder(), boss) {
            @Override public Vec3 getSourcePosition() { return source; }
        };
        float before = player.getHealth() + player.getAbsorptionAmount();
        attempts++;
        player.hurt(attack, PantheonCombat.modeFor(boss).attackDamage(amount));
        boolean hit = player.getHealth() + player.getAbsorptionAmount() < before;
        if (hit) hits++;
        return hit;
    }

    boolean escapes(List<ServerPlayer> players, Vec3 proposed, Vec3 beamStart, Vec3 beamEnd, double radius) {
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            Vec3 torso = at.add(0, .85, 0);
            if (!inZone(at, .6) && (proposed == null || horizontal(at, proposed) > ZONE_RADIUS + .6)
                    && (beamEnd == null || nearest(beamStart, beamEnd, torso).distanceTo(torso) > radius + .6))
                continue;
            boolean found = false;
            for (int i = 0; i < 12 && !found; i++) {
                Vec3 exit = at.add(Vec3.directionFromRotation(0, i * 30).scale(Math.max(3.5, radius + 1.4)));
                Vec3 body = exit.add(0, .85, 0);
                if (flatArea(exit, .55) && !inZone(exit, .6)
                        && (proposed == null || horizontal(exit, proposed) > ZONE_RADIUS + .6)
                        && (beamEnd == null || nearest(beamStart, beamEnd, body).distanceTo(body) > radius + .6)
                        && walkable(player, at, exit)) found = true;
            }
            if (!found) return false;
        }
        return true;
    }

    private boolean walkable(ServerPlayer player, Vec3 from, Vec3 to) {
        for (int i = 1; i <= 7; i++) {
            Vec3 point = from.lerp(to, i / 7.0);
            AABB box = player.getBoundingBox().move(point.subtract(player.position()));
            if (boss.level().getBlockCollisions(player, box).iterator().hasNext()) return false;
        }
        return true;
    }

    boolean flatArea(Vec3 at, double width) {
        if (Math.abs(at.x - 1.5) + width > 30 || Math.abs(at.z - 86.5) + width > 30) return false;
        for (double x : new double[]{-width, 0, width}) for (double z : new double[]{-width, 0, width}) {
            BlockPos floor = BlockPos.containing(at.x + x, FLOOR - .01, at.z + z);
            if (!boss.level().getBlockState(floor).isFaceSturdy(boss.level(), floor, Direction.UP)
                    || !boss.level().getBlockState(floor.above()).getCollisionShape(boss.level(), floor.above()).isEmpty()
                    || !boss.level().getFluidState(floor.above()).isEmpty()) return false;
        }
        return true;
    }

    private boolean inZone(Vec3 at, double extra) {
        return zones.stream().anyMatch(zone -> horizontal(at, zone.at) <= ZONE_RADIUS + extra);
    }

    private Vec3 clip(Vec3 from, Vec3 to) {
        return blockRay(from, to).getLocation();
    }

    private net.minecraft.world.phys.BlockHitResult blockRay(Vec3 from, Vec3 to) {
        return boss.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, boss));
    }

    private boolean visible(Vec3 from, Vec3 to) { return clip(from, to).distanceToSqr(to) < .00001; }

    static Vec3 nearest(Vec3 from, Vec3 to, Vec3 point) {
        Vec3 span = to.subtract(from);
        double length = span.lengthSqr();
        return length < 1e-10 ? from : from.add(span.scale(Mth.clamp(point.subtract(from).dot(span) / length, 0, 1)));
    }

    private static double horizontal(Vec3 a, Vec3 b) { return a.subtract(b).horizontalDistance(); }

    private void flash(String texture, Vec3 at, Vec3 normal, float size, int duration) {
        if (flashes.size() >= 24) flashes.removeFirst();
        flashes.add(new Flash(texture, at, normal, size, boss.tickCount, duration));
    }

    CompoundTag snapshot() {
        CompoundTag tag = new CompoundTag();
        ListTag orbsTag = new ListTag(), zonesTag = new ListTag(), flashTag = new ListTag();
        for (Orb orb : orbs) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("id", orb.id);
            AzatothPlayback.write(entry, "at", orb.at);
            AzatothPlayback.write(entry, "prev", orb.previous);
            orbsTag.add(entry);
        }
        for (Zone zone : zones) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("start", zone.start);
            AzatothPlayback.write(entry, "at", zone.at);
            AzatothPlayback.write(entry, "hand", zone.hand);
            zonesTag.add(entry);
        }
        for (Flash flash : flashes) {
            CompoundTag entry = new CompoundTag();
            entry.putString("texture", flash.texture);
            entry.putInt("start", flash.start);
            entry.putInt("duration", flash.duration);
            entry.putFloat("size", flash.size);
            AzatothPlayback.write(entry, "at", flash.at);
            AzatothPlayback.write(entry, "normal", flash.normal);
            flashTag.add(entry);
        }
        tag.put("orbs", orbsTag);
        tag.put("zones", zonesTag);
        tag.put("flashes", flashTag);
        if (!columns.isEmpty()) {
            ListTag columnsTag = new ListTag();
            for (Column column : columns) {
                CompoundTag entry = new CompoundTag();
                AzatothPlayback.write(entry, "at", column.at);
                AzatothPlayback.write(entry, "prev", column.previous);
                AzatothPlayback.write(entry, "end", column.end);
                columnsTag.add(entry);
            }
            tag.putInt("columns_start", columnsStart);
            tag.put("columns", columnsTag);
        }
        giga.snapshot(tag);
        if (active != null && (active.move.cooldownKey() == Move.TELEPORT || active.move == Move.VOID))
            AzatothPlayback.write(tag, "marked", active.point);
        if (beamFrom != null && beamTo != null) {
            AzatothPlayback.write(tag, "beam_from", beamFrom);
            AzatothPlayback.write(tag, "beam_to", beamTo);
        }
        return tag;
    }
}
