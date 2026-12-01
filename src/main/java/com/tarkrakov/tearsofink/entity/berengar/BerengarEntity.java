package com.tarkrakov.tearsofink.entity.berengar;

import static com.tarkrakov.tearsofink.entity.berengar.BerengarTuning.*;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class BerengarEntity extends PathfinderMob implements TrialBoss {
    private static final EntityDataAccessor<CompoundTag> STATE =
            SynchedEntityData.defineId(BerengarEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final EntityDataAccessor<CompoundTag> EFFECTS =
            SynchedEntityData.defineId(BerengarEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private static final DustParticleOptions INK = new DustParticleOptions(new Vector3f(.09f, .06f, .15f), 1.4f);
    private static final String[] BLADES = {"r_sword", "l_sword"};
    private final ServerBossEvent bar = new ServerBossEvent(getType().getDescription(),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final Map<UUID, Float> threat = new HashMap<>();
    private final Map<Move, Long> ready = new EnumMap<>(Move.class);
    private final List<Set<UUID>> contacts = new ArrayList<>(List.of(new HashSet<>(), new HashSet<>(), new HashSet<>()));
    private final List<Front> fronts = new ArrayList<>();
    private final List<Sword> swords = new ArrayList<>();
    private final Map<UUID, Long> lastWaveHit = new HashMap<>();

    private BerengarEncounter encounter;
    private ServerPlayer target;
    private ServerPlayer ruptureVictim;
    private Move move, lastMove;
    private int chain, tickInClip, jumpTick, jumpTicks;
    private int strikes = 3;
    private long readyAt, repathAt, lastDetour;
    private Path detour;
    private String clip = "idle", previousClip = "idle";
    private float oldSeconds, previousSeconds;
    private Vec3 aim = new Vec3(0, 0, 1), jumpFrom, jumpTo;
    private Vec3 burstOrigin;
    private long burstTick = Long.MIN_VALUE;
    private boolean fighting, intro, phaseTwo, pendingPhase, pendingLethal, inDamage, finaleComplete, finaleLanding, hooked;
    private float clientPrevious, clientSeconds;
    private long sequence, clientSequence = -1;

    private record Front(Vec3 origin, Vec3 direction, int kind, long start, Set<UUID> hits) {}
    private record Sword(Vec3 position, Vec3 previous, Vec3 velocity, Quaternionf rotation, Quaternionf previousRotation,
                         Vec3 axis, float spin, boolean landed, boolean left) {}

    public BerengarEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.ARMOR, ARMOR)
                .add(Attributes.ARMOR_TOUGHNESS, TOUGHNESS).add(Attributes.MOVEMENT_SPEED, RUN_SPEED)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 64);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(STATE, new CompoundTag());
        data.define(EFFECTS, new CompoundTag());
    }

    public void setEncounter(BerengarEncounter encounter) {
        this.encounter = encounter;
    }

    public String visualClip() {
        var tag = entityData.get(STATE);
        return tag.isEmpty() ? "idle" : tag.getString("clip");
    }

    public float visualTime(float partial) {
        return Mth.lerp(partial, clientPrevious, clientSeconds);
    }

    public BerengarPose visualPose(float partial) {
        var tag = entityData.get(STATE);
        float time = visualTime(partial);
        if (tag.isEmpty()) return BerengarPose.sample("idle", time);
        return pose(visualClip(), time, tag.getString("previous"), tag.getFloat("previousTime"));
    }

    public boolean phaseTwo() { return entityData.get(STATE).getBoolean("phaseTwo"); }
    public CompoundTag visualEffects() { return entityData.get(EFFECTS); }

    private void updateClient() {
        CompoundTag tag = entityData.get(STATE);
        if (tag.isEmpty()) {
            clientPrevious = clientSeconds;
            clientSeconds += .05f;
            return;
        }
        float serverTime = tag.getFloat("time");
        long serial = tag.getLong("sequence");
        if (serial != clientSequence) {
            clientPrevious = clientSeconds = serverTime;
            clientSequence = serial;
        } else {
            clientPrevious = clientSeconds;
            clientSeconds += Mth.clamp(.05f + (serverTime - clientSeconds) * .18f, .015f, .09f);
            clientSeconds = Math.min(clientSeconds, Math.max(clientPrevious, serverTime + .10f));
        }
    }

    @Override public void beginFight(int players) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(partyHealth(players));
        setHealth(getMaxHealth());
        fighting = true;
        intro = true;
        if (encounter != null && prepareJump(encounter.entranceLanding())) {
            face(jumpTo);
            play("leap_start");
        } else {
            intro = false;
            pause();
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!fighting || intro || pendingPhase || pendingLethal || clip.equals("empower")
                || encounter == null || !(source.getEntity() instanceof ServerPlayer player)
                || !encounter.opponents().contains(player)) return false;
        float before = getHealth();
        inDamage = true;
        try {
            boolean hit = super.hurt(source, amount);
            if (hit) threat.merge(player.getUUID(), before - getHealth(), (a, b) -> Math.min(120, a + b));
            return hit;
        } finally {
            inDamage = false;
        }
    }

    @Override public void setHealth(float health) {
        if (inDamage) {
            switch (BerengarCombat.healthEvent(health, getMaxHealth(), phaseTwo)) {
                case EMPOWER -> {
                    health = getMaxHealth() * PHASE_THRESHOLD;
                    pendingPhase = true;
                }
                case FINALE -> {
                    health = 1;
                    pendingLethal = true;
                }
                case NONE -> {}
            }
        }
        super.setHealth(health);
    }

    @Override public boolean lethalPending() { return pendingLethal; }
    @Override public boolean finaleComplete() { return finaleComplete; }
    @Override public String combatStatus() {
        return "Berengar " + (phaseTwo ? 2 : 1) + " / " + clip + " / " + chain
                + " / t=" + tickInClip + " / fronts=" + fronts.size() + " / swords=" + swords.size()
                + " / landed=" + swords.stream().filter(Sword::landed).count();
    }

    @Override public void beginFinale() {
        fighting = false;
        setInvulnerable(true);
        bar.setProgress(0);
        cancelTravel();
        fronts.clear();
        finaleLanding = !supported(getBoundingBox());
        if (!finaleLanding) beginDeathClip();
    }

    private void beginDeathClip() {
        finaleLanding = false;
        play("death");
        sound("death_effort", position());
    }

    @Override public void remove(RemovalReason reason) {
        bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            updateClient();
            return;
        }
        if (finaleLanding) {
            if (supported(getBoundingBox())) beginDeathClip();
            else return;
        }
        if (!fighting && !clip.equals("death")) return;
        getNavigation().stop();
        tickInClip++;
        float time = tickInClip / 20f;
        if (clip.equals("death")) {
            death(server, time);
        } else if (!pendingLethal && encounter != null) {
            List<ServerPlayer> players = encounter.opponents();
            for (var player : List.copyOf(bar.getPlayers())) if (!players.contains(player)) bar.removePlayer(player);
            for (var player : players) bar.addPlayer(player);
            bar.setProgress(getHealth() / getMaxHealth());
            if (pendingPhase && !clip.equals("leap_loop")) {
                pendingPhase = false;
                fronts.clear();
                cancelTravel();
                move = null;
                sound("empower_voice", position());
                play("empower");
            } else if (!players.isEmpty()) {
                tickFronts(server, players);
                advance(server, players, time);
            }
        }
        oldSeconds = tickInClip / 20f;
        publish(server);
    }

    private void advance(ServerLevel server, List<ServerPlayer> players, float time) {
        switch (clip) {
            case "empower" -> {
                if (crossed(time, .42f)) sound("empower_build", position());
                if (crossed(time, EMPOWER_IMPACT)) {
                    phaseTwo = true;
                    setHealth(getMaxHealth() * PHASE_RECOVERY);
                    burstOrigin = position();
                    burstTick = server.getGameTime();
                    sound("empower_burst", position());
                    radial(players, EMPOWER_RADIUS, EMPOWER_DAMAGE, .72, contacts.getFirst());
                }
                if (time >= BerengarPose.duration(clip)) pause();
            }
            case "leap_start" -> {
                if (crossed(time, .55f)) sound("leap_step", position());
                if (time >= BerengarPose.duration(clip)) {
                    if (jumpTo == null) { pause(); return; }
                    jumpTick = 0;
                    jumpFrom = position();
                    setNoGravity(true);
                    sound("leap_takeoff", position());
                    play("leap_loop");
                }
            }
            case "leap_loop" -> fly();
            case "leap_land" -> {
                if (crossed(time, LEAP_IMPACT) && supported(getBoundingBox())) {
                    sound("leap_land", position());
                    if (!intro) radial(players, LEAP_RADIUS, LEAP_DAMAGE, .58, contacts.getFirst());
                    ring(server, position(), LEAP_RADIUS, 36);
                }
                if (time >= BerengarPose.duration(clip)) {
                    if (!intro && phaseTwo && lastMove == Move.RUPTURE && canHook(players, 2)) {
                        start(Move.HOOK);
                    } else pause();
                    intro = false;
                }
            }
            case "series" -> series(players, time);
            case "hook" -> hook(players, time);
            case "hook_miss" -> {
                if (time >= BerengarPose.duration(clip)) pause();
            }
            case "rupture" -> rupture(server, players, time);
            case "dash" -> dash(players, time);
            default -> think(players, time);
        }
    }

    private void think(List<ServerPlayer> players, float time) {
        long now = level().getGameTime();
        if (now >= repathAt || !players.contains(target)) {
            target = players.stream().min(java.util.Comparator.comparingDouble(player ->
                    distanceTo(player) - Math.min(6, threat.getOrDefault(player.getUUID(), 0f) * .065)
                            + (hasLineOfSight(player) ? 0 : 9))).orElse(null);
            threat.replaceAll((id, damage) -> damage * .82f);
            repathAt = now + 30;
        }
        if (target == null) return;
        double distance = distanceTo(target);
        face(target.position());
        if (now >= readyAt && hasLineOfSight(target)) {
            Move choice = choose(distance, now);
            if (choice != null) {
                chain = 0;
                start(choice);
                return;
            }
        }
        if (now < readyAt || distance < MELEE_REACH * .72 && hasLineOfSight(target)) {
            if (!clip.equals("idle")) play("idle");
            if (crossed(time, 1.15f) || (int)(oldSeconds / 4) != (int)(time / 4))
                sound(phaseTwo ? "breath_ink" : "breath", position());
            return;
        }
        boolean run = distance > 10 || phaseTwo;
        String locomotion = run ? "run" : "walk";
        if (!clip.equals(locomotion)) play(locomotion);
        else if (crossed(time, .35f + 2 * (int)(oldSeconds / 2))
                || crossed(time, 1.35f + 2 * (int)(oldSeconds / 2)))
            sound(run ? "run_step" : "step", position());
        Vec3 step = aim.scale(run ? RUN_SPEED : WALK_SPEED);
        if (!groundMove(step)) {
            if (now >= lastDetour) {
                detour = getNavigation().createPath(target, 1);
                lastDetour = now + 12;
            }
            if (detour != null && !detour.isDone()) {
                if (horizontal(detour.getNextEntityPos(this).subtract(position())).lengthSqr() <= .64) detour.advance();
                if (!detour.isDone()) {
                    Vec3 toward = horizontal(detour.getNextEntityPos(this).subtract(position())).normalize();
                    if (toward.lengthSqr() > .1 && groundMove(toward.scale(step.length()))) {
                        face(position().add(toward));
                        return;
                    }
                }
            }
            Vec3 side = new Vec3(-step.z, 0, step.x);
            if (!groundMove(side)) groundMove(side.reverse());
        }
    }

    private Move choose(double distance, long now) {
        var options = new ArrayList<Move>();
        for (Move candidate : Move.values()) {
            if (candidate.inRange(distance) && (phaseTwo || candidate != Move.INK_SERIES))
                addChoices(options, candidate, candidate.weight, now);
        }
        return options.isEmpty() ? null : options.get(random.nextInt(options.size()));
    }

    private void addChoices(List<Move> options, Move candidate, int weight, long now) {
        if (ready.getOrDefault(candidate, 0L) > now) return;
        for (int i = 0; i < (candidate == lastMove ? 1 : weight); i++) options.add(candidate);
    }

    private void start(Move next) {
        lastMove = move == null ? lastMove : move;
        move = next;
        detour = null;
        chain++;
        long now = level().getGameTime();
        ready.put(next, now + (phaseTwo ? next.secondCooldown : next.firstCooldown));
        if (target != null) face(target.position());
        TearsOfInk.LOGGER.debug("Berengar {} chose {} (chain {}, phase {})", getUUID(), next, chain, phaseTwo ? 2 : 1);
        switch (next) {
            case SERIES, INK_SERIES -> {
                strikes = phaseTwo && next == Move.SERIES && chain == 1 && random.nextFloat() < ALT_SERIES_CHANCE ? 2 : 3;
                play("series");
            }
            case HOOK -> { hooked = false; play("hook"); }
            case RUPTURE -> { ruptureVictim = null; play("rupture"); }
            case DASH -> { play("dash"); sound("dash", position()); }
            case LEAP -> {
                Vec3 lead = target == null ? position() : target.position().add(target.getDeltaMovement().scale(4));
                if (prepareJump(lead)) play("leap_start");
                else pause();
            }
        }
    }

    private void pause() {
        cancelTravel();
        if (move != null) lastMove = move;
        move = null;
        chain = 0;
        readyAt = level().getGameTime() + (phaseTwo ? PHASE_TWO_PAUSE : PHASE_ONE_PAUSE);
        play("idle");
    }

    private void play(String next) { playFrom(next, 0); }

    private void playFrom(String next, int initialTick) {
        previousClip = clip;
        previousSeconds = tickInClip / 20f;
        clip = next;
        sequence++;
        tickInClip = initialTick;
        oldSeconds = initialTick / 20f;
        for (int i = 0; i < contacts.size(); i++) contacts.set(i, new HashSet<>());
    }

    private boolean crossed(float time, float event) { return BerengarCombat.crossed(oldSeconds, time, event); }

    private static BerengarPose rawPose(String clip, float time) {
        if (clip.equals("series")) return BerengarPose.series(time);
        BerengarPose pose = BerengarPose.sample(clip, time);
        float flight = switch (clip) {
            case "leap_start" -> Mth.clamp((time - 1) / .15f, 0, 1);
            case "leap_loop" -> 1;
            case "leap_land" -> 1 - Mth.clamp(time / LEAP_IMPACT, 0, 1);
            default -> 0;
        };
        return pose.offsetRootY(10 * flight);
    }

    private static BerengarPose pose(String clip, float time, String before, float from) {
        BerengarPose next = rawPose(clip, time);
        if (time >= .18f || clip.equals("leap_loop") || clip.equals("death")) return next;
        return rawPose(before, from).blend(next, time / .18f);
    }

    private void face(Vec3 position) {
        Vec3 direction = horizontal(position.subtract(position()));
        if (direction.lengthSqr() < 1e-6) return;
        aim = direction.normalize();
        float yaw = (float) Math.toDegrees(Math.atan2(-aim.x, aim.z));
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
    }

    private void series(List<ServerPlayer> players, float time) {
        for (int strike = 0; strike < strikes; strike++) {
            float offset = .75f * strike;
            var window = BerengarCombat.slash(strike);
            if (time < offset || oldSeconds >= window.close()) continue;
            if (target != null && players.contains(target) && time < offset + .25f) {
                face(move == Move.INK_SERIES ? target.position() : BerengarCombat.slashAim(position(), target.position(), strike));
                if (move == Move.SERIES && time > offset + .10f && distanceTo(target) > 3.2)
                    groundMove(aim.scale(.085));
            }
            if (crossed(time, offset + .39f)) sound(switch (strike) {
                case 0 -> "slash_right";
                case 1 -> "slash_left";
                default -> "slash_double";
            }, position());
            if (move == Move.INK_SERIES && crossed(time, offset + SLASH_OPEN)) {
                Vec3 origin = position().add(aim.scale(1.3)).add(0, 1.65, 0);
                fronts.add(new Front(origin, aim, strike, level().getGameTime(), contacts.get(strike)));
                sound("ink_launch", origin);
            }
            float from = Math.max(oldSeconds, window.open());
            float to = Math.min(time, window.close());
            if (window.spans(oldSeconds, time)) blades(players, from, to, strike, false);
        }
        if (time < (strikes == 3 ? BerengarPose.SERIES_LENGTH : 1.50f)) return;
        if (strikes == 2 && target != null && players.contains(target)) start(Move.RUPTURE);
        else if (move == Move.INK_SERIES && phaseTwo && chain + 3 <= CHAIN_BUDGET
                && target != null && players.contains(target) && distanceTo(target) <= 15
                && distanceTo(target) > DASH_MINIMUM && random.nextFloat() < INK_DASH_CHANCE) start(Move.DASH);
        else pause();
    }

    private void hook(List<ServerPlayer> players, float time) {
        if (crossed(time, .31f)) sound("hook_ready", position());
        if (crossed(time, .52f)) sound("hook_swing", position());
        float from = Math.max(oldSeconds, HOOK_OPEN);
        float to = Math.min(time, HOOK_CLOSE);
        if (to >= from) blades(players, from, to, 0, true);
        if (crossed(time, HOOK_CLOSE) && !hooked) {
            playFrom("hook_miss", BerengarCombat.hookMissStartTick());
        } else if (hooked && time >= 1.02f) {
            start(Move.SERIES);
        }
    }

    private boolean canHook(List<ServerPlayer> players, int reserved) {
        return chain + reserved <= CHAIN_BUDGET && target != null && players.contains(target)
                && distanceTo(target) <= HOOK_REACH && hasLineOfSight(target)
                && ready.getOrDefault(Move.HOOK, 0L) <= level().getGameTime();
    }

    private void blades(List<ServerPlayer> players, float from, float to, int strike, boolean pull) {
        Set<UUID> hit = contacts.get(strike);
        for (int blade = 0; blade < BLADES.length; blade++) {
            if (!pull && strike < 2 && strike != blade) continue;
            Matrix4f before = swordTransform(BLADES[blade], from);
            Matrix4f after = swordTransform(BLADES[blade], to);
            for (float[] cube : BerengarExport.CUTTING_BOXES[blade]) {
                int slices = Math.max(1, (int) Math.ceil(cube[5] / 3.2f));
                for (int point = 0; point <= slices; point++) {
                    float z = cube[2] + cube[5] * point / slices;
                    for (int edge = 0; edge < 3; edge++) {
                        float y = cube[1] + cube[4] * edge / 2;
                        Vec3 a = transformPoint(before, 0, y, z);
                        Vec3 b = transformPoint(after, 0, y, z);
                        checkBladeSegment(players, strike, pull, hit, a, b);
                    }
                }
            }
        }
    }

    private void checkBladeSegment(List<ServerPlayer> players, int strike, boolean pull, Set<UUID> hit, Vec3 a, Vec3 b) {
        for (ServerPlayer player : players) {
            if (hit.contains(player.getUUID()) || (pull && hooked)) continue;
            AABB box = player.getBoundingBox().inflate(.16);
            Vec3 contact = box.contains(a) ? a : box.clip(a, b).orElse(null);
            if (contact == null || !clear(position().add(0, 1.3, 0), player.getBoundingBox().getCenter())
                    || !clear(position().add(0, 1.3, 0), contact)) continue;
            if (!strike(player, pull ? HOOK_DAMAGE : strike == 2 ? DOUBLE_DAMAGE : SLASH_DAMAGE,
                    hit, position())) continue;
            if (!pull) sound("blade_hit", player.position());
            else if (pull(player)) sound("hook_grab", player.position());
        }
    }

    private boolean pull(ServerPlayer player) {
        Vec3 destination = position().add(aim.scale(2.4));
        Vec3 step = horizontal(destination.subtract(player.position()));
        Vec3 impulse = step.normalize().scale(Math.min(1.65, step.length() * .58));
        for (double fraction : new double[]{1, .68, .34}) {
            Vec3 delta = impulse.scale(fraction);
            Vec3 next = player.position().add(delta);
            AABB box = player.getBoundingBox().move(delta);
            if (!encounter.allows(next) || !clear(player.position().add(0, .45, 0), next.add(0, .45, 0))
                    || !level().noCollision(player, box) || !supported(box)) continue;
            hooked = true;
            target = player;
            player.push(delta.x, .08, delta.z);
            player.hurtMarked = true;
            return true;
        }
        return false;
    }

    private Matrix4f swordTransform(String bone, float time) {
        return new Matrix4f().rotateY((float) Math.toRadians(180 - getYRot()))
                .scale(-SCALE / 16, -SCALE / 16, SCALE / 16).translate(0, -24, 0)
                .mul(pose(clip, time, previousClip, previousSeconds).transform(bone));
    }

    private Vec3 transformPoint(Matrix4f matrix, float x, float y, float z) {
        Vector3f point = matrix.transformPosition(x, y, z, new Vector3f());
        return position().add(point.x, point.y, point.z);
    }

    private void rupture(ServerLevel server, List<ServerPlayer> players, float time) {
        if (time < .7f) {
            if (target != null && players.contains(target)) face(target.position());
            if (time >= .32f && time < .61f) groundMove(aim.scale(.125));
        }
        if (crossed(time, 1.33f)) sound(phaseTwo ? "roar_ink" : "roar", position());
        if (crossed(time, RUPTURE_IMPACT) && supported(getBoundingBox())) {
            sound("rupture_impact", position());
            ruptureVictim = radial(players, RUPTURE_RADIUS, RUPTURE_DAMAGE, .88, contacts.getFirst());
            ring(server, position(), RUPTURE_RADIUS, 55);
            sound("rupture_ring", position());
            Vec3 origin = position().add(0, .55, 0);
            fronts.add(new Front(origin, aim, 3, server.getGameTime(), new HashSet<>()));
            sound("rupture_front", origin);
        }
        if (time < BerengarPose.duration(clip) || fronts.stream().anyMatch(f -> f.kind == 3)) return;
        if (ruptureVictim != null && players.contains(ruptureVictim)) {
            target = ruptureVictim;
            start(Move.LEAP);
        } else pause();
    }

    private void dash(List<ServerPlayer> players, float time) {
        if (time >= .25f && time <= .71f && groundMove(aim.scale(DASH_SPEED))) {
            for (ServerPlayer player : players) {
                if (getBoundingBox().inflate(.42, 0, .42).intersects(player.getBoundingBox())
                        && clear(position().add(0, 1, 0), player.getBoundingBox().getCenter())
                        && strike(player, DASH_DAMAGE, contacts.getFirst(), position())) {
                    sound("dash_hit", player.position());
                }
            }
        }
        if (time >= BerengarPose.duration(clip)) {
            if (canHook(players, 2) && random.nextFloat() < (phaseTwo ? SECOND_DASH_HOOK_CHANCE : FIRST_DASH_HOOK_CHANCE)) start(Move.HOOK);
            else pause();
        }
    }

    private boolean prepareJump(Vec3 wanted) {
        Vec3 origin = position();
        Vec3 distance = horizontal(wanted.subtract(origin));
        double length = Math.min(LEAP_REACH, distance.length());
        Vec3 endpoint = origin.add(distance.normalize().scale(length));
        int ticks = Mth.clamp((int)(13 + length * .74), 14, 25);
        if (length < 1.8 || !encounter.allows(endpoint)
                || !supported(getBoundingBox().move(endpoint.subtract(origin)))) return false;
        for (int tick = 1; tick <= ticks * 2; tick++) {
            Vec3 step = BerengarCombat.arc(origin, endpoint, tick / (ticks * 2.0));
            if (!encounter.allows(step) || !level().noCollision(this, getBoundingBox().move(step.subtract(origin))))
                return false;
        }
        jumpTo = endpoint;
        jumpTicks = ticks;
        return true;
    }

    private void fly() {
        jumpTick++;
        Vec3 next = BerengarCombat.arc(jumpFrom, jumpTo, Math.min(1, jumpTick / (double) jumpTicks));
        if (jumpTick == jumpTicks / 2) sound("leap_air", position());
        boolean moved = moveBody(next.subtract(position()), false);
        if (!moved || jumpTick >= jumpTicks) {
            setNoGravity(false);
            setDeltaMovement(Vec3.ZERO);
            play("leap_land");
        }
    }

    private void cancelTravel() {
        setNoGravity(false);
        setDeltaMovement(Vec3.ZERO);
        jumpTo = null;
    }

    private boolean groundMove(Vec3 delta) { return moveBody(delta, true); }

    private boolean moveBody(Vec3 delta, boolean ground) {
        Vec3 end = position().add(delta);
        AABB box = getBoundingBox().move(delta);
        if (!encounter.allows(end) || !level().noCollision(this, box) || (ground && !supported(box))) return false;
        Vec3 before = position();
        move(MoverType.SELF, delta);
        return position().distanceToSqr(before.add(delta)) < .02;
    }

    private boolean supported(AABB box) {
        return level().getBlockCollisions(this, box.deflate(.06, 0, .06).move(0, -.16, 0)).iterator().hasNext();
    }

    private boolean clear(Vec3 from, Vec3 to) {
        return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this))
                .getType() == HitResult.Type.MISS;
    }

    private static Vec3 horizontal(Vec3 value) { return new Vec3(value.x, 0, value.z); }

    private boolean strike(ServerPlayer player, float damage, Set<UUID> hit, Vec3 origin) {
        if (!hit.add(player.getUUID())) return false;
        DamageSource source = new DamageSource(damageSources().mobAttack(this).typeHolder(), this) {
            @Override public Vec3 getSourcePosition() { return origin; }
        };
        float health = player.getHealth() + player.getAbsorptionAmount();
        return player.hurt(source, damage) && player.getHealth() + player.getAbsorptionAmount() < health;
    }

    private ServerPlayer radial(List<ServerPlayer> players, double radius, float damage, double impulse, Set<UUID> hits) {
        ServerPlayer victim = null;
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(position());
            if (Math.abs(offset.y) > 2 || offset.horizontalDistanceSqr() > radius * radius
                    || !clear(position().add(0, .7, 0), player.getBoundingBox().getCenter())
                    || !strike(player, damage, hits, position())) continue;
            Vec3 away = horizontal(offset).normalize().scale(impulse);
            player.push(away.x, .19, away.z);
            player.hurtMarked = true;
            if (victim == null || distanceTo(player) < distanceTo(victim)) victim = player;
            if (clip.equals("rupture")) lastWaveHit.put(player.getUUID(), level().getGameTime());
        }
        return victim;
    }

    private void tickFronts(ServerLevel server, List<ServerPlayer> players) {
        long now = server.getGameTime();
        fronts.removeIf(front -> {
            boolean slam = front.kind == 3;
            double speed = slam ? FRONT_SPEED : INK_SPEED;
            double range = slam ? FRONT_RANGE : INK_RANGE;
            double distance = (now - front.start) * speed;
            if (distance > range) return true;
            Vec3 edge = front.origin.add(front.direction.scale(distance));
            Vec3 side = new Vec3(-front.direction.z, 0, front.direction.x);
            if (!clear(front.origin, edge)) return true;
            double width = slam ? FRONT_WIDTH : slashWidth(front.kind, distance / range);
            if (slam) {
                for (int i = -3; i <= 3; i++) {
                    Vec3 point = edge.add(side.scale(width * i / 3));
                    if (clear(front.origin, point)) server.sendParticles(INK, point.x, point.y, point.z, 2, .14, .08, .14, 0);
                }
            }
            if (!slam && now - front.start == 4) sound("ink_air", edge);
            for (ServerPlayer player : players) {
                Vec3 at = player.getBoundingBox().getCenter();
                Vec3 offset = at.subtract(front.origin);
                double along = offset.dot(front.direction);
                if (!BerengarCombat.frontContact(distance, speed, width, slam ? 1.15 : 1.75,
                        along, offset.dot(side), offset.y) || !clear(front.origin, at)) continue;
                if (slam && now - lastWaveHit.getOrDefault(player.getUUID(), -100L) < 10) continue;
                if (strike(player, slam ? FRONT_DAMAGE : INK_DAMAGE, front.hits, edge.subtract(front.direction))) {
                    sound(slam ? "rupture_hit" : "ink_hit", at);
                    if (slam) {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0), this);
                        if (ruptureVictim == null) ruptureVictim = player;
                    }
                }
            }
            return false;
        });
    }

    private static double slashWidth(int kind, double progress) {
        return 1.6 * (.76 + .30 * progress) * (kind == 2 ? 1.14 : .94);
    }

    private void ring(ServerLevel server, Vec3 origin, double radius, int count) {
        for (int i = 0; i < count; i++) {
            double angle = 2 * Math.PI * i / count;
            Vec3 to = origin.add(radius * Math.cos(angle), .2, radius * Math.sin(angle));
            if (clear(origin.add(0, .2, 0), to)) server.sendParticles(INK, to.x, to.y, to.z, 2, .14, .10, .14, 0);
        }
    }

    private void death(ServerLevel server, float time) {
        if (crossed(time, SWORD_RELEASE)) {
            for (int sword = 0; sword < BLADES.length; sword++) {
                String blade = BLADES[sword];
                Matrix4f matrix = swordTransform(blade, SWORD_RELEASE);
                Vec3 at = transformPoint(matrix, 0, 0, -24);
                Vec3 before = transformPoint(swordTransform(blade, SWORD_RELEASE - .05f), 0, 0, -24);
                Vec3 velocity = at.subtract(before).scale(.82).add(aim.scale(.17)).add(0, .14, 0);
                if (velocity.length() > 1.6) velocity = velocity.normalize().scale(1.6);
                // The world matrix contains two sign flips. Remove uniform model scale for a proper rotation.
                Quaternionf rotation = matrix.getUnnormalizedRotation(new Quaternionf()).normalize();
                swords.add(new Sword(at, at, velocity, rotation, rotation, new Vec3(-aim.z, .35, aim.x).normalize(),
                        sword == 0 ? .27f : -.25f, false, sword == 1));
                sound(sword == 0 ? "sword_throw_right" : "sword_throw_left", at);
            }
        }
        for (int i = 0; i < swords.size(); i++) {
            Sword sword = swords.get(i);
            if (sword.landed) {
                if (!sword.position.equals(sword.previous)) swords.set(i, new Sword(sword.position, sword.position,
                        Vec3.ZERO, sword.rotation, sword.rotation, sword.axis, 0, true, sword.left));
                continue;
            }
            Vec3 velocity = sword.velocity.add(0, -.065, 0).scale(.988);
            Vec3 next = sword.position.add(velocity);
            var collision = server.clip(new ClipContext(sword.position, next, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, this));
            boolean contact = collision.getType() != HitResult.Type.MISS;
            if (contact) {
                next = collision.getLocation().add(Vec3.atLowerCornerOf(collision.getDirection().getNormal()).scale(.07));
                sound("sword_land", next);
            }
            Quaternionf rotation = new Quaternionf(sword.rotation);
            rotation.premul(new Quaternionf().rotationAxis(sword.spin, (float) sword.axis.x,
                    (float) sword.axis.y, (float) sword.axis.z));
            boolean floor = contact && collision.getDirection() == net.minecraft.core.Direction.UP;
            if (floor) {
                Vec3 bladeDirection = transformDirection(rotation);
                float heading = (float) Math.atan2(-bladeDirection.x, -bladeDirection.z);
                rotation = new Quaternionf().rotationY(heading).rotateZ((float) Math.PI / 2);
            } else if (contact) {
                Vec3 normal = Vec3.atLowerCornerOf(collision.getDirection().getNormal());
                velocity = velocity.subtract(normal.scale(1.35 * velocity.dot(normal))).scale(.56);
            }
            swords.set(i, new Sword(next, sword.position, velocity, rotation, sword.rotation, sword.axis,
                    sword.spin, floor, sword.left));
        }
        if (crossed(time, 6.55f)) sound("chest", position().add(0, 2.9, 0));
        if (crossed(time, 7.92f)) sound("dissolve", position());
        if (time >= 7.92f && time <= DEATH_COMPLETE && tickInClip % 2 == 0) {
            for (int i = 0; i < 13; i++) {
                double x = getX() + (random.nextDouble() - .5) * 2.8;
                double z = getZ() + (random.nextDouble() - .5) * 2.8;
                double y = getY() + .2 + random.nextDouble() * 4.5;
                server.sendParticles(new net.minecraft.core.particles.DustColorTransitionOptions(
                        new Vector3f(.11f, .05f, .18f), new Vector3f(.42f, .23f, .60f), 1.1f), x, y, z,
                        0, (x - getX()) * .16, .04 + random.nextDouble() * .13, (z - getZ()) * .16, 1);
            }
        }
        if (time >= DEATH_COMPLETE) finaleComplete = true;
    }

    private static Vec3 transformDirection(Quaternionf rotation) {
        Vector3f direction = rotation.transform(new Vector3f(0, 0, -1));
        return new Vec3(direction.x, direction.y, direction.z);
    }

    private void publish(ServerLevel server) {
        var state = new CompoundTag();
        state.putString("clip", clip);
        state.putString("previous", previousClip);
        state.putFloat("previousTime", previousSeconds);
        state.putFloat("time", tickInClip / 20f);
        state.putLong("sequence", sequence);
        state.putBoolean("phaseTwo", phaseTwo);
        entityData.set(STATE, state);
        var effects = new CompoundTag();
        long age = server.getGameTime() - burstTick;
        if (burstOrigin != null && age < 28) {
            vec(effects, "burst", burstOrigin);
            effects.putInt("burstAge", (int) age);
        }
        var slash = new net.minecraft.nbt.ListTag();
        for (Front front : fronts) {
            if (front.kind == 3) continue;
            var tag = new CompoundTag();
            vec(tag, "origin", front.origin);
            vec(tag, "direction", front.direction);
            tag.putInt("kind", front.kind);
            tag.putInt("ticks", (int)(server.getGameTime() - front.start));
            slash.add(tag);
        }
        effects.put("slashes", slash);
        var thrown = new net.minecraft.nbt.ListTag();
        for (Sword sword : swords) {
            var tag = new CompoundTag();
            vec(tag, "at", sword.position);
            vec(tag, "last", sword.previous);
            Quaternionf q = sword.rotation;
            tag.putFloat("qx", q.x);
            tag.putFloat("qy", q.y);
            tag.putFloat("qz", q.z);
            tag.putFloat("qw", q.w);
            q = sword.previousRotation;
            tag.putFloat("px", q.x);
            tag.putFloat("py", q.y);
            tag.putFloat("pz", q.z);
            tag.putFloat("pw", q.w);
            tag.putBoolean("left", sword.left);
            thrown.add(tag);
        }
        effects.put("swords", thrown);
        entityData.set(EFFECTS, effects);
    }

    private static void vec(CompoundTag parent, String key, Vec3 value) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", value.x);
        tag.putDouble("y", value.y);
        tag.putDouble("z", value.z);
        parent.put(key, tag);
    }

    public static Vec3 readVec(CompoundTag parent, String key) {
        if (!parent.contains(key, Tag.TAG_COMPOUND)) return Vec3.ZERO;
        var tag = parent.getCompound(key);
        return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }

    private void sound(String event, Vec3 at) {
        BerengarSounds.play(this, event, at);
    }
}
