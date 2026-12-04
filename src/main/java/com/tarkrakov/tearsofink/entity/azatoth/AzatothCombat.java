package com.tarkrakov.tearsofink.entity.azatoth;

import static com.tarkrakov.tearsofink.entity.azatoth.AzatothTuning.*;

import com.tarkrakov.tearsofink.TearsOfInk;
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
    private enum Move {
        PROJECTILE("cast_projectile", 100, 80), VOID("cast_void", 95, 65),
        REPULSE("cast_repulse", 100, 75), TELEPORT("teleport", 90, 45),
        BEAM("beam_start", 160, 120), DASH("dash", 100, 100);

        final String clip;
        final int firstCooldown, secondCooldown;

        Move(String clip, int firstCooldown, int secondCooldown) {
            this.clip = clip;
            this.firstCooldown = firstCooldown;
            this.secondCooldown = secondCooldown;
        }
    }

    private record Plan(Move move, Vec3 point) {}
    private record Zone(Vec3 at, Vec3 hand, int start) {}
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
    private final Map<Move, Integer> ready = new EnumMap<>(Move.class);
    private final Map<UUID, Integer> lastBeamContact = new HashMap<>();
    private final List<Orb> orbs = new ArrayList<>();
    private final List<Zone> zones = new ArrayList<>();
    private final List<Flash> flashes = new ArrayList<>();
    private Move opener;
    private Plan active;
    private int next, chain, attempts, hits, orbId, lastOrbImpact;
    private boolean linking, secondZone, beamAborted;
    private Vec3 dashFrom, aim, beamFrom, beamTo;
    private String decision = "idle";

    AzatothCombat(AzatothEntity boss) { this.boss = boss; }

    static List<String> diagnostics() {
        return List.of("projectile", "void", "repulse", "teleport", "beam", "dash");
    }

    boolean diagnose(String name, ServerPlayer target, List<ServerPlayer> players) {
        for (Move move : Move.values()) {
            if (!move.name().equalsIgnoreCase(name)) continue;
            Plan plan = plan(move, target, players, false);
            if (plan == null) return false;
            chain = 0;
            opener = move;
            linking = false;
            start(plan, target, "operator");
            return true;
        }
        return false;
    }

    String status() {
        return decision + " / chain=" + chain + " / orb=" + orbs.size() + " / zone=" + zones.size()
                + " / hits=" + hits + "/" + attempts + " / pause=" + Math.max(0, next - boss.tickCount)
                + " / pos=" + boss.blockPosition().toShortString();
    }

    void recover(int ticks) { next = boss.tickCount + ticks; }
    boolean holdsPosition() { return active != null && (active.move == Move.BEAM || active.move == Move.DASH); }
    boolean mayApproach() { return active != null || !linking && boss.tickCount >= next; }
    boolean mayTurn() {
        if (active == null) return true;
        return switch (active.move) {
            case BEAM -> boss.seconds() < 1.8f && aim == null;
            case REPULSE -> boss.seconds() < .72f;
            case DASH, TELEPORT -> false;
            default -> true;
        };
    }

    void clear() {
        active = null;
        beamFrom = beamTo = aim = null;
        orbs.clear();
        zones.clear();
        flashes.clear();
        lastBeamContact.clear();
        linking = false;
        chain = 0;
    }

    void tick(List<ServerPlayer> players, ServerPlayer target, String clip, float before, float time) {
        if (!boss.attacksAllowed()) return;
        tickOrbs(players);
        if (!boss.attacksAllowed()) return;
        tickZones(players);
        if (!boss.attacksAllowed()) return;
        flashes.removeIf(flash -> boss.tickCount - flash.start >= flash.duration);
        if (active != null) {
            run(players, target, clip, before, time);
            return;
        }
        if (target == null || boss.tickCount < next) return;
        if (linking) {
            Move[] continuation = switch (opener) {
                case VOID -> {
                    if (chain != 1) yield new Move[]{Move.BEAM};
                    if (secondZone) yield new Move[]{Move.VOID, Move.REPULSE, Move.BEAM, Move.TELEPORT};
                    yield new Move[]{Move.REPULSE, Move.TELEPORT, Move.BEAM};
                }
                case PROJECTILE -> chain == 1 ? new Move[]{Move.TELEPORT, Move.BEAM} : new Move[]{Move.BEAM};
                default -> new Move[0];
            };
            for (Move move : continuation) {
                Plan plan = plan(move, target, players, true);
                if (plan != null) {
                    start(plan, target, "continuation of " + opener);
                    return;
                }
            }
            linking = false;
            decision = "recovery: no safe continuation";
            recover(24);
            return;
        }
        Plan choice = null;
        double best = Double.NEGATIVE_INFINITY;
        for (Move move : Move.values()) {
            Plan plan = plan(move, target, players, true);
            if (plan == null) continue;
            double distance = horizontal(target.position(), boss.position());
            double score = switch (move) {
                case PROJECTILE -> distance > 7 ? 8 : 4;
                case VOID -> distance > 4 ? 8.5 : 6;
                case REPULSE -> 12;
                case TELEPORT -> boss.second() && distance > 13 ? 13 : distance > 14 ? 8 : 3;
                case BEAM -> distance > 9 ? 10 : 4;
                case DASH -> distance > 12 ? 9 : 2;
            };
            score += boss.getRandom().nextDouble() * 3 - (move == opener ? 15 : 0);
            if (score > best) { choice = plan; best = score; }
        }
        if (choice == null) {
            decision = "holding: range, line of sight, cooldown or escape";
            recover(6);
            return;
        }
        opener = choice.move;
        chain = 0;
        start(choice, target, "opener");
    }

    private Plan plan(Move move, ServerPlayer target, List<ServerPlayer> players, boolean cooldown) {
        if (cooldown && boss.tickCount < ready.getOrDefault(move, 0)) return null;
        double distance = horizontal(target.position(), boss.position());
        boolean visible = boss.hasLineOfSight(target);
        Vec3 position = boss.position();
        return switch (move) {
            case PROJECTILE -> visible && distance < RANGE - 2 && orbs.size() <= orbLimit() - 2 ? new Plan(move, null) : null;
            case VOID -> {
                if (!visible || distance > 24 || zones.size() >= (boss.group() == 1 ? 2 : 3)) yield null;
                Vec3 velocity = target.getDeltaMovement().multiply(1, 0, 1);
                if (velocity.length() > .15) velocity = velocity.normalize().scale(.15);
                Vec3 p = target.position().add(velocity.scale(7)).with(Direction.Axis.Y, FLOOR);
                yield flatArea(p, ZONE_RADIUS) && escapes(players, p, null, null) ? new Plan(move, p) : null;
            }
            case REPULSE -> !boss.air() && visible && distance <= REPULSE_RADIUS && target.getY() < FLOOR + 2.4
                    && escapes(players, null, null, null) ? new Plan(move, null) : null;
            case TELEPORT -> {
                if (boss.air()) yield null;
                Vec3 at = teleportSite(target, players);
                yield at == null ? null : new Plan(move, at);
            }
            case BEAM -> {
                if (!visible || distance < 4 || distance > RANGE - 2) yield null;
                Vec3 from = boss.pose(0).staff(position, boss.getYRot());
                yield escapes(players, null, from, feetAim(target)) ? new Plan(move, null) : null;
            }
            case DASH -> {
                if (boss.air() || boss.second() || distance < 10 || distance > 23) yield null;
                Vec3 to = position.add(target.position().subtract(position).multiply(1, 0, 1).normalize().scale(DASH_DISTANCE));
                yield boss.clearTravel(position, to) && !inZone(to, .7) ? new Plan(move, to) : null;
            }
        };
    }

    private Vec3 teleportSite(ServerPlayer target, List<ServerPlayer> players) {
        Vec3 back = boss.position().subtract(target.position()).multiply(1, 0, 1).normalize();
        if (back.lengthSqr() < .01) back = boss.forward();
        Vec3 best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int angle : new int[]{65, -65, 110, -110, 150, -150, 25, -25}) {
            for (double range : new double[]{7, 9}) {
                Vec3 at = target.position().add(back.yRot(angle * Mth.DEG_TO_RAD).scale(range))
                        .with(Direction.Axis.Y, FLOOR + LOW_HEIGHT);
                if (at.distanceTo(boss.position()) < 4 || !safeArrival(at, players)) continue;
                if (!visible(at.add(0, 2.1, 0), target.getEyePosition())) continue;
                double score = 9 - Math.abs(7.5 - range) - .07 * at.distanceTo(boss.position())
                        + boss.getRandom().nextDouble() * .8;
                if (score > bestScore) { best = at; bestScore = score; }
            }
        }
        return best;
    }

    private boolean safeArrival(Vec3 at, List<ServerPlayer> players) {
        return boss.canStand(at) && !inZone(at, .9) && players.stream().noneMatch(p -> horizontal(p.position(), at) < 3)
                && flatArea(at, 1.4);
    }

    private void start(Plan plan, ServerPlayer target, String why) {
        active = plan;
        Move move = plan.move;
        chain++;
        if (chain == 1) secondZone = boss.second() && move == Move.VOID && boss.getRandom().nextFloat() < .24f;
        decision = why + " / " + move.name().toLowerCase(Locale.ROOT) + " vs " + target.getScoreboardName();
        ready.put(move, boss.tickCount + (boss.second() ? move.secondCooldown : move.firstCooldown));
        boss.turn(target.position(), move == Move.DASH ? 40 : 14);
        boss.play(move.clip);
        aim = beamFrom = beamTo = null;
        beamAborted = false;
        Vec3 at = boss.position();
        switch (move) {
            case PROJECTILE -> boss.sound("orb_form", boss.pose(0).hand(at, boss.getYRot()));
            case REPULSE -> boss.sound("repulse_ready", at);
            case TELEPORT -> {
                boss.sound("teleport_open", at);
                boss.sound("teleport_open", plan.point);
            }
            case BEAM -> boss.sound("beam_charge", boss.pose(0).staff(at, boss.getYRot()));
            case DASH -> { dashFrom = at; boss.sound("dash", at); }
            default -> {}
        }
        TearsOfInk.LOGGER.debug("Azatoth {} {}", boss.getUUID(), boss.combatStatus());
    }

    private void run(List<ServerPlayer> players, ServerPlayer target, String clip, float before, float time) {
        switch (active.move) {
            case PROJECTILE -> {
                if (target != null) for (float mark : ORB_MARKS) {
                    if (crossed(before, time, mark)) releaseOrbs(target, mark);
                    if (crossed(before, time, mark - .30f) && mark > 1) boss.sound("orb_form", hand(time));
                }
            }
            case VOID -> {
                if (crossed(before, time, VOID) && escapes(players, active.point, null, null)) {
                    Vec3 at = active.point;
                    zones.add(new Zone(at, hand(VOID), boss.tickCount));
                    boss.sound("zone_form", at);
                }
            }
            case REPULSE -> {
                if (crossed(before, time, FLICK)) repulse(players);
            }
            case TELEPORT -> {
                if (crossed(before, time, SNAP) && target != null && safeArrival(active.point, players)) {
                    Vec3 from = boss.position();
                    Vec3 at = active.point;
                    boss.sound("teleport_snap", hand(SNAP));
                    flash("teleport_burst", from.add(0, 1.2, 0), Vec3.ZERO, 3.8f, 13);
                    boss.snap(at);
                    flash("teleport_burst", at.add(0, 1.2, 0), Vec3.ZERO, 3.8f, 13);
                    boss.sound("teleport_fold", from);
                    boss.sound("teleport_fold", at);
                }
            }
            case DASH -> {
                if (dashFrom != null && !boss.moveSafely(dashFrom.lerp(active.point, AzatothPose.smooth(time))))
                    dashFrom = null;
            }
            case BEAM -> {
                if (runBeam(players, target, clip, before, time)) return;
            }
        }
        if (boss.attacksAllowed() && time >= AzatothPose.length(clip)) finish();
    }

    private void finish() {
        Move last = active.move;
        active = null;
        beamFrom = beamTo = aim = null;
        boss.play("");
        linking = boss.second() && last != Move.BEAM && chain < 3
                && (opener == Move.PROJECTILE && (last == Move.PROJECTILE || last == Move.TELEPORT)
                || opener == Move.VOID && (last == Move.VOID || last == Move.TELEPORT || last == Move.REPULSE));
        if (linking) {
            recover(8 + boss.getRandom().nextInt(5));
            if (last == Move.VOID && chain == 1 && secondZone) next = Math.max(next, ready.get(Move.VOID));
        } else if (boss.second()) recover(20 + boss.getRandom().nextInt(11));
        else recover((boss.air() ? 24 : 16) + boss.getRandom().nextInt(9));
    }

    private Vec3 hand(float time) { return boss.pose(time).hand(boss.position(), boss.getYRot()); }
    private Vec3 staff(float time) { return boss.pose(time).staff(boss.position(), boss.getYRot()); }

    private void releaseOrbs(ServerPlayer target, float mark) {
        Vec3 at = hand(mark);
        Vec3 direction = target.position().add(0, .95, 0).subtract(at).normalize();
        for (float split : new float[]{-.145f, .145f}) {
            if (orbs.size() >= orbLimit()) break;
            Vec3 velocity = direction.yRot(split).scale(ORB_SPEED);
            orbs.add(new Orb(target.getUUID(), ++orbId, boss.tickCount, at, velocity));
        }
        boss.sound("orb_release", at);
    }

    private int orbLimit() { return boss.group() == 1 ? 8 : 12; }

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
                        if (!boss.attacksAllowed()) return;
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
        flash("repulse_wave", boss.position().add(forward.scale(1.7)).add(0, 1.3, 0), forward, 6, 12);
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(boss.position()).multiply(1, 0, 1);
            if (offset.length() > REPULSE_RADIUS || offset.normalize().dot(forward) < REPULSE_DOT
                    || Math.abs(player.getY() - boss.getY()) > 2.3 || !visible(hand, player.getEyePosition())) continue;
            Vec3 push = offset.normalize();
            Vec3 landing = player.position().add(push.scale(3.6));
            boolean safe = flatArea(landing, .55) && !inZone(landing, .8)
                    && walkable(player, player.position(), landing);
            boolean hit = damage(player, boss.position(), REPULSE_DAMAGE);
            if (!boss.attacksAllowed()) return;
            if (hit && safe && player.isAlive()) {
                player.push(push.x * .82, .22, push.z * .82);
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
            if (crossed(before, time, 1.80f)) {
                Vec3 release = boss.pose(BEAM).staff(boss.position(), boss.getYRot());
                aim = toward.subtract(release).normalize();
                beamAborted = target == null || !escapes(players, null, release, toward);
            }
            if (aim != null && !beamAborted) setBeam(from);
            if (crossed(before, time, BEAM)) {
                if (beamAborted || aim == null) {
                    beamFrom = beamTo = null;
                    boss.play("beam_end");
                    boss.sound("beam_end", from);
                } else {
                    boss.play("beam_loop");
                    lastBeamContact.clear();
                    boss.sound("beam_release", from);
                    beamDamage(players);
                }
                return true;
            }
            return true;
        }
        if (clip.equals("beam_loop")) {
            if (time >= BEAM_TICKS / 20f) {
                boss.play("beam_end");
                boss.sound("beam_end", beamFrom);
                return true;
            }
            setBeam(staff(time));
            beamDamage(players);
            return true;
        }
        return false;
    }

    private void setBeam(Vec3 from) {
        beamFrom = from;
        beamTo = clip(from, from.add(aim.scale(RANGE)));
    }

    private void beamDamage(List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            if (boss.tickCount < lastBeamContact.getOrDefault(player.getUUID(), 0)) continue;
            Vec3 middle = player.getBoundingBox().getCenter();
            Vec3 nearest = nearest(beamFrom, beamTo, middle);
            // Check the player's vertical capsule, including crouched model heights.
            double y = Mth.clamp(nearest.y, player.getBoundingBox().minY + .2, player.getBoundingBox().maxY - .15);
            Vec3 body = new Vec3(middle.x, y, middle.z);
            nearest = nearest(beamFrom, beamTo, body);
            if (nearest.distanceToSqr(body) > Mth.square(BEAM_RADIUS + .26)
                    || !visible(nearest, body)) continue;
            lastBeamContact.put(player.getUUID(), boss.tickCount + BEAM_CONTACT_TICKS);
            damage(player, beamFrom, BEAM_DAMAGE);
            if (!boss.attacksAllowed()) return;
        }
    }

    private boolean damage(ServerPlayer player, Vec3 source, float amount) {
        if (!player.isAlive() || !boss.attacksAllowed()) return false;
        DamageSource attack = new DamageSource(boss.damageSources().mobAttack(boss).typeHolder(), boss) {
            @Override public Vec3 getSourcePosition() { return source; }
        };
        float before = player.getHealth() + player.getAbsorptionAmount();
        attempts++;
        player.hurt(attack, amount);
        boolean hit = player.getHealth() + player.getAbsorptionAmount() < before;
        if (hit) hits++;
        return hit;
    }

    private boolean escapes(List<ServerPlayer> players, Vec3 proposed, Vec3 beamStart, Vec3 selected) {
        Vec3 beamEnd = beamStart == null ? null : clip(beamStart,
                beamStart.add(selected.subtract(beamStart).normalize().scale(RANGE)));
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            Vec3 torso = at.add(0, .85, 0);
            if (!inZone(at, .6) && (proposed == null || horizontal(at, proposed) > ZONE_RADIUS + .6)
                    && (beamEnd == null || nearest(beamStart, beamEnd, torso).distanceTo(torso) > BEAM_RADIUS + .6))
                continue;
            boolean found = false;
            for (int i = 0; i < 12 && !found; i++) {
                Vec3 exit = at.add(Vec3.directionFromRotation(0, i * 30).scale(3.5));
                Vec3 body = exit.add(0, .85, 0);
                if (flatArea(exit, .55) && !inZone(exit, .6)
                        && (proposed == null || horizontal(exit, proposed) > ZONE_RADIUS + .6)
                        && (beamEnd == null || nearest(beamStart, beamEnd, body).distanceTo(body) > BEAM_RADIUS + .6)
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

    private boolean flatArea(Vec3 at, double width) {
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
        if (active != null && (active.move == Move.TELEPORT || active.move == Move.VOID))
            AzatothPlayback.write(tag, "marked", active.point);
        if (beamFrom != null && beamTo != null) {
            AzatothPlayback.write(tag, "beam_from", beamFrom);
            AzatothPlayback.write(tag, "beam_to", beamTo);
        }
        return tag;
    }
}
