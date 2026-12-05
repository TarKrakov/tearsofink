package com.tarkrakov.tearsofink.entity.berengar;

import static com.tarkrakov.tearsofink.entity.berengar.BerengarTuning.*;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.pantheon.BerengarMusic;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import com.tarkrakov.tearsofink.travel.CombatAttribution;
import java.util.ArrayList;
import java.util.Comparator;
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
    private static final EntityDataAccessor<Integer> ASCENSION_AURA =
            SynchedEntityData.defineId(BerengarEntity.class, EntityDataSerializers.INT);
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
    private final Map<Move, Long> usedAt = new EnumMap<>(Move.class);
    private final Map<Move, Integer> uses = new EnumMap<>(Move.class);
    private final Map<UUID, Motion> motion = new HashMap<>();
    private final List<InkBurst> inkBursts = new ArrayList<>();
    private final List<Set<UUID>> contacts = new ArrayList<>(List.of(new HashSet<>(), new HashSet<>(), new HashSet<>()));
    private final List<Front> fronts = new ArrayList<>();
    private final List<Sword> swords = new ArrayList<>();
    private final Map<UUID, Long> lastWaveHit = new HashMap<>();
    private final Set<UUID> volleyTargets = new HashSet<>();

    private BerengarEncounter encounter;
    private ServerPlayer target;
    private ServerPlayer ruptureVictim;
    private Move move, lastMove, lastOpener, combo;
    private int chain, tickInClip, jumpTick, jumpTicks;
    private int pullRemaining, seriesHits, landedSlashes, stompHits;
    private double dashTravel;
    private long dashStoppedAt;
    private float sliceYaw;
    private Vec3 sliceOrigin, pullDestination;
    private ServerPlayer pulling;
    private boolean capturedSeries, dashStopped, leapStruck;
    private String decision = "waiting";
    private long startedChain;
    private long readyAt, repathAt, lastDetour, nextComboAt, stompRetryAt;
    private Path detour;
    private String clip = "idle", previousClip = "idle";
    private float oldSeconds, previousSeconds, elapsed, clipOffset;
    private Vec3 aim = new Vec3(0, 0, 1), jumpFrom, jumpTo;
    private Vec3 burstOrigin;
    private Vec3 slashDirection = new Vec3(0, 0, 1);
    private long burstTick = Long.MIN_VALUE;
    private boolean fighting, intro, phaseTwo, pendingPhase, pendingLethal, inDamage, finaleComplete, finaleLanding, hooked;
    private final BerengarPlayback playback = new BerengarPlayback();
    private long sequence;

    private record Motion(Vec3 position, Vec3 step, Vec3 velocity) {}
    private record InkBurst(Vec3 origin, float radius, long start) {}
    private record Front(Vec3 origin, Vec3 direction, int kind, long start, long cast, double range,
                         double minimumAlong, float damage, Set<UUID> hits) {}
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
        data.define(ASCENSION_AURA, 0);
        data.define(STATE, new CompoundTag());
        data.define(EFFECTS, new CompoundTag());
    }

    public void setEncounter(BerengarEncounter encounter) {
        this.encounter = encounter;
    }

    public record VisualFrame(String clip, float time, BerengarPose pose, boolean phaseTwo, CompoundTag effects) {}

    public VisualFrame visualFrame(float partial) {
        BerengarPlayback.Frame frame = playback.frame();
        return new VisualFrame(frame.clip(), frame.time(partial), frame.pose(partial), frame.phaseTwo(), frame.effects());
    }

    public boolean phaseTwo() { return level().isClientSide ? playback.frame().phaseTwo() : phaseTwo; }

    @Override public void beginFight(int players) {
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(PantheonCombat.modeFor(this).bossHealth(partyHealth(players)));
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

    /** Check the elevated approach before inviting the party into the scene. */
    public boolean canIntroduce() {
        intro = true;
        try {
            return encounter != null && prepareJump(encounter.entranceLanding());
        } finally {
            intro = false;
            jumpTo = null;
        }
    }

    public boolean introducing() { return intro; }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!Float.isFinite(amount) || !fighting || intro || pendingPhase || pendingLethal || clip.equals("empower")
                || encounter == null || !(level() instanceof ServerLevel level)) return false;
        ServerPlayer player = PantheonTemple.isTemple(level) ? PantheonCombat.responsibleFighter(this, source)
                : CombatAttribution.resolve(level, source, entity -> encounter.allows(entity.position())).player();
        if (player == null || !encounter.opponents().contains(player)) return false;
        float before = getHealth();
        inDamage = true;
        try {
            boolean hit = super.hurt(source, amount);
            if (hit && getHealth() < before) threat.merge(player.getUUID(), before - getHealth(), (a, b) -> Math.min(120, a + b));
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

    /** Read-only score state; the phase flag changes at the burst, before the awakening clip ends. */
    public BerengarMusic.Stage musicStage() {
        if (pendingLethal || finaleLanding || clip.equals("death")) return BerengarMusic.Stage.FINALE;
        if (!fighting) return BerengarMusic.Stage.OFF;
        if (clip.equals("empower")) return BerengarMusic.Stage.AWAKENING;
        if (pendingPhase) return BerengarMusic.Stage.FADING;
        return phaseTwo ? BerengarMusic.Stage.SECOND : BerengarMusic.Stage.FIRST;
    }

    @Override public boolean lethalPending() { return pendingLethal; }
    @Override public boolean finaleComplete() { return finaleComplete; }
    @Override public String combatStatus() {
        return "Berengar " + (phaseTwo ? 2 : 1) + " / " + clip + " / " + chain
                + " / t=" + tickInClip + " / fronts=" + fronts.size() + " / swords=" + swords.size()
                + " / landed=" + swords.stream().filter(Sword::landed).count()
                + " / move=" + move + " / decisions=" + uses + " / dash=" + String.format(java.util.Locale.ROOT, "%.2f", dashTravel)
                + " / seriesHits=" + seriesHits + " / strokeMask=" + landedSlashes
                + " / combo=" + combo + " / target=" + (target == null ? "-" : target.getScoreboardName())
                + " / stompHits=" + stompHits
                + " / " + decision;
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

    @Override public float ascensionAuraVisibility(float partialTick) {
        var frame = playback.frame();
        if (!frame.clip().equals("death")) return 1;
        return 1 - Mth.clamp((frame.time(partialTick) - 6.62f) / 1.28f, 0, 1);
    }

    @Override public int ascensionAuraStage() { return entityData.get(ASCENSION_AURA); }

    @Override public void setAscensionAuraStage(int stage) {
        if (!level().isClientSide) entityData.set(ASCENSION_AURA, Mth.clamp(stage, 0, 3));
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            playback.advance(entityData.get(STATE), entityData.get(EFFECTS));
            return;
        }
        if (finaleLanding) {
            if (supported(getBoundingBox())) beginDeathClip();
            else return;
        }
        if (!fighting && !clip.equals("death")) return;
        getNavigation().stop();
        tickInClip++;
        float time = elapsed = clipTime();
        sliceOrigin = position();
        sliceYaw = getYRot();
        if (clip.equals("death")) {
            death(server, time);
        } else if (!pendingLethal && encounter != null) {
            List<ServerPlayer> players = encounter.opponents();
            sampleMotion(players);
            for (var player : List.copyOf(bar.getPlayers())) if (!players.contains(player)) bar.removePlayer(player);
            for (var player : players) bar.addPlayer(player);
            bar.setProgress(getHealth() / getMaxHealth());
            if (pendingPhase && !clip.equals("leap_loop")) {
                pendingPhase = false;
                fronts.clear();
                pulling = null;
                cancelTravel();
                move = null;
                sound("empower_voice", position());
                play("empower");
            } else if (!players.isEmpty()) {
                tickFronts(server, players);
                tickPull(players);
                advance(server, players, time);
            }
        }
        oldSeconds = clipTime();
        publish(server);
    }

    private void advance(ServerLevel server, List<ServerPlayer> players, float time) {
        if (combo == Move.STOMP && !clip.equals("dash")) {
            prepareStomp(players, time);
            return;
        }
        if (move != null && combo != Move.INK_VOLLEY && combo != Move.STOMP
                && !players.contains(target) && !clip.equals("leap_loop")
                && !clip.equals("leap_land")) {
            pause("target left");
            return;
        }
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
                if (!intro && crossed(time, LEAP_LOCK) && !lockCombatJump(players, time)) {
                    pause("leap blocked");
                    return;
                }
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
                boolean domination = combo == Move.DOMINATION;
                if (crossed(time, LEAP_IMPACT) && supported(getBoundingBox())) {
                    sound("leap_land", position());
                    if (!intro) {
                        leapStruck = slam(server, players, LEAP_RADIUS, domination ? DOMINATION_DAMAGE : LEAP_DAMAGE,
                                .58, LEAP_INK_RADIUS) != null;
                    }
                    ring(server, position(), LEAP_RADIUS, 36);
                }
                float landEnd = domination ? DOMINATION_LAND_END
                        : phaseTwo && !intro ? PHASE_TWO_LEAP_LAND_END : BerengarPose.duration(clip);
                if (time >= landEnd) {
                    boolean endingIntro = intro;
                    if (domination) {
                        if (!players.contains(target)) target = nearestOpponent(players);
                        continueCombo(chain == combo.steps.size() ? "domination complete" : "next domination leap");
                    } else if (!endingIntro && phaseTwo && leapStruck && lastMove == Move.RUPTURE && canLink(Move.HOOK, players)) {
                        start(Move.HOOK, "rupture leap landed in hook reach");
                    } else pause(endingIntro ? "intro complete" : "leap complete");
                    intro = false;
                }
            }
            case "series" -> series(players, time);
            case "hook" -> hook(server, players, time);
            case "hook_miss" -> {
                float missEnd = phaseTwo ? PHASE_TWO_HOOK_MISS_END : BerengarPose.duration(clip);
                if (time >= missEnd) pause();
            }
            case "rupture" -> rupture(server, players, time);
            case "dash" -> dash(server, players, time);
            case "walk" -> {
                if (combo == Move.DOUBLE_PURSUIT && move == Move.SERIES) pursuitReset();
                else think(players, time);
            }
            default -> think(players, time);
        }
    }

    private void think(List<ServerPlayer> players, float time) {
        long now = level().getGameTime();
        if (now >= repathAt || !players.contains(target)) {
            target = players.stream().min(Comparator.comparingDouble(player ->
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
                startedChain = now;
                beginOpener(choice, now, "range " + (int) distance);
                return;
            }
        }
        if (now < readyAt || distance < MELEE_REACH * .72 && hasLineOfSight(target)) {
            if (!clip.equals("idle")) play("idle");
            if (crossed(time, 1.15f) || (int)(oldSeconds / 4) != (int)(time / 4))
                sound(phaseTwo ? "breath_ink" : "breath", position());
            return;
        }
        pursue(time, distance > HOOK_REACH || phaseTwo || retreat() > .13);
    }

    private void pursue(float time, boolean run) {
        long now = level().getGameTime();
        String locomotion = run ? "run" : "walk";
        if (!clip.equals(locomotion)) play(locomotion);
        else if (crossed(time, .35f + 2 * (int)(oldSeconds / 2))
                || crossed(time, 1.35f + 2 * (int)(oldSeconds / 2)))
            sound(run ? "run_step" : "step", position());
        Vec3 pursuit = horizontal(target.position().add(prediction(5, 1.45)).subtract(position())).normalize();
        Vec3 step = pursuit.scale(run ? RUN_SPEED : WALK_SPEED);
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
        Move best = null, repeat = null;
        int score = Integer.MIN_VALUE;
        double retreat = retreat();
        for (Move candidate : Move.values()) {
            if (!available(candidate, distance, now)) continue;
            if (candidate == lastOpener) {
                repeat = candidate;
                continue;
            }
            long age = now - usedAt.getOrDefault(candidate, now - HISTORY_DECAY_TICKS);
            int recent = age >= HISTORY_DECAY_TICKS ? 0 : uses.getOrDefault(candidate, 0);
            int priority = BerengarCombat.priority(candidate, distance, retreat, age, recent);
            if (priority > score) {
                best = candidate;
                score = priority;
            }
        }
        // Keep variety when an alternative is legal. A sole legal attack has its own repeat floor.
        if (best != null || repeat == null) return best;
        return BerengarCombat.canRepeatOpener(phaseTwo, now - usedAt.getOrDefault(repeat, now)) ? repeat : null;
    }

    private boolean available(Move candidate, double distance, long now) {
        return candidate.inRange(distance) && candidate.availableInPhase(phaseTwo)
                && (!candidate.special() || now >= nextComboAt)
                && ready.getOrDefault(candidate, 0L) <= now && candidate.fits(chain);
    }

    private boolean canLink(Move next, List<ServerPlayer> players) {
        return target != null && players.contains(target) && hasLineOfSight(target)
                && available(next, distanceTo(target), level().getGameTime());
    }

    private void beginOpener(Move choice, long now, String reason) {
        lastOpener = choice;
        if (!choice.special()) {
            start(choice, reason);
            return;
        }
        combo = choice;
        remember(choice, now);
        if (combo == Move.STOMP) {
            stompHits = 0;
            windupStomp(STOMP_WINDUP);
            return;
        }
        if (combo == Move.INK_VOLLEY) volleyTargets.add(target.getUUID());
        continueCombo(reason);
    }

    private void continueCombo(String reason) {
        if (chain < combo.steps.size()) start(combo.steps.get(chain), reason);
        else pause(reason);
    }

    private void remember(Move technique, long now) {
        usedAt.put(technique, now);
        uses.merge(technique, 1, Integer::sum);
        ready.put(technique, now + technique.cooldown(PantheonCombat.modeFor(this), phaseTwo));
    }

    private void start(Move next, String reason) {
        remember(next, level().getGameTime());
        capturedSeries = next == Move.SERIES && move == Move.HOOK;
        if (move != null) lastMove = move;
        move = next;
        chain++;
        detour = null;
        decision = reason;
        if (target != null) face(target.position());
        TearsOfInk.LOGGER.debug("Berengar {} chose {} (chain {}, phase {}): {}", getUUID(), next, chain, phaseTwo ? 2 : 1, reason);
        switch (next) {
            case SERIES, INK_SERIES -> {
                seriesHits = landedSlashes = 0;
                slashDirection = aim;
                play("series");
            }
            case HOOK -> { hooked = false; play("hook"); }
            case RUPTURE -> { ruptureVictim = null; play("rupture"); }
            case DASH -> {
                dashTravel = 0;
                dashStopped = false;
                play("dash");
                sound("dash", position());
            }
            case LEAP -> {
                jumpTo = null;
                leapStruck = false;
                play("leap_start");
            }
            default -> throw new IllegalArgumentException("Expected a Berengar technique, got " + next);
        }
    }

    private void pause() { pause("recovery"); }

    private void pause(String reason) {
        cancelTravel();
        pulling = null;
        if (move != null) lastMove = move;
        int recovery = intro || clip.equals("empower")
                ? (intro ? 28 : 16) + (chain >= 3 ? LONG_CHAIN_PAUSE : 0)
                : BerengarCombat.recoveryTicks(phaseTwo, chain) + (combo == null ? 0 : SPECIAL_CHAIN_RECOVERY);
        if (chain > 0) TearsOfInk.LOGGER.debug("Berengar chain ended: {} moves, {} ticks, {}", chain,
                level().getGameTime() - startedChain, reason);
        move = null;
        if (combo != null) nextComboAt = level().getGameTime() + SPECIAL_CHAIN_REST;
        combo = null;
        volleyTargets.clear();
        chain = 0;
        decision = reason;
        readyAt = level().getGameTime() + recovery;
        play("idle");
    }

    private void play(String next) { playFrom(next, 0); }

    private void playFrom(String next, float offset) {
        previousClip = clip;
        previousSeconds = elapsed;
        clip = next;
        sequence++;
        tickInClip = 0;
        clipOffset = offset;
        oldSeconds = elapsed = clipTime();
        for (int i = 0; i < contacts.size(); i++) contacts.set(i, new HashSet<>());
    }

    private boolean rangedSeries() { return clip.equals("series") && move == Move.INK_SERIES; }

    private float clipTime() {
        if (clip.equals("series") && capturedSeries) {
            int opener = Math.round(SLASH_OPEN * 20 / CAPTURE_OPENER_RATE);
            return tickInClip <= opener ? tickInClip * CAPTURE_OPENER_RATE / 20
                    : SLASH_OPEN + (tickInClip - opener) * SERIES_RATE / 20;
        }
        return clipOffset + tickInClip * clipRate(0) / 20;
    }

    private float clipRate(float time) {
        if (combo == Move.RUPTURE_TRIO && clip.equals("rupture")) return BerengarCombat.ruptureRate(chain);
        if (combo == Move.DOMINATION && clip.startsWith("leap_")) return BerengarCombat.dominationRate(chain);
        return BerengarCombat.clipRate(clip, intro, rangedSeries(), capturedSeries, time);
    }

    private void sampleMotion(List<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            Vec3 at = player.position();
            Motion former = motion.get(player.getUUID());
            Vec3 step = former == null ? Vec3.ZERO : at.subtract(former.position);
            if (step.lengthSqr() > 2.25) step = Vec3.ZERO;
            Vec3 velocity = former == null ? step : former.velocity.lerp(step, .40);
            motion.put(player.getUUID(), new Motion(at, step, velocity));
        }
        if (level().getGameTime() % TARGET_SAMPLE_TICKS == 0)
            motion.keySet().removeIf(id -> players.stream().noneMatch(player -> player.getUUID().equals(id)));
    }

    private Vec3 velocity() {
        Motion sample = target == null ? null : motion.get(target.getUUID());
        return sample == null ? Vec3.ZERO : sample.velocity;
    }

    private Vec3 prediction(double ticks, double cap) { return BerengarCombat.lead(velocity(), ticks, cap); }

    private double retreat() {
        return target == null ? 0 : velocity().dot(horizontal(target.position().subtract(position())).normalize());
    }

    private boolean crossed(float time, float event) { return BerengarCombat.crossed(oldSeconds, time, event); }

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
        boolean pursuit = combo == Move.DOUBLE_PURSUIT;
        boolean volley = combo == Move.INK_VOLLEY;
        for (int strike = 0; strike < (pursuit ? 2 : 3); strike++) {
            float offset = .75f * strike;
            var window = BerengarCombat.slash(strike);
            if (time < offset || oldSeconds >= window.close()) continue;
            if (target != null && players.contains(target) && oldSeconds < offset + SLASH_LOCK) {
                Vec3 predicted = target.position().add(prediction(rangedSeries() ? 5 : 3, 1.25));
                Vec3 toward = horizontal(predicted.subtract(position())).normalize();
                if (toward.lengthSqr() > 0) slashDirection = toward;
                face(rangedSeries() ? predicted : BerengarCombat.slashAim(position(), predicted, strike));
                if (!rangedSeries() && time > offset + .10f && distanceTo(target) > PULL_RANGE) {
                    groundMove(horizontal(predicted.subtract(position())).normalize().scale(.14));
                } else if (capturedSeries && strike == 0 && distanceTo(target) < 3) {
                    groundMove(horizontal(position().subtract(target.position())).normalize().scale(.09));
                }
            }
            if (crossed(time, offset + .35f)) sound(switch (strike) {
                case 0 -> "slash_right";
                case 1 -> "slash_left";
                default -> "slash_double";
            }, position());
            if (phaseTwo && crossed(time, window.open())) {
                boolean closeSeries = !rangedSeries();
                Vec3 origin = position().add(slashDirection.scale(INK_ORIGIN_OFFSET)).add(0, 1.65, 0);
                fronts.add(new Front(origin, slashDirection, strike, level().getGameTime(), sequence,
                        closeSeries ? CLOSE_INK_RANGE : INK_RANGE, BerengarCombat.inkMinimumTravel(closeSeries),
                        volley ? VOLLEY_DAMAGE : closeSeries ? CLOSE_INK_DAMAGE : INK_DAMAGE, contacts.get(strike)));
                sound("ink_launch", origin);
            }
            if (!volley && window.spans(oldSeconds, time)) blades(players, time, window, strike, false);
        }
        if (pursuit) {
            if (time >= PURSUIT_CUTS_END) {
                if (chain == combo.steps.size()) pause("double pursuit complete");
                else {
                    play("walk");
                    sound("step", position());
                }
            }
            return;
        }
        // Exit before the double only from an independent series with a viable rupture.
        if (phaseTwo && !capturedSeries && move == Move.SERIES && chain == 1
                && crossed(time, 1.50f) && seriesHits > 0 && canLink(Move.RUPTURE, players)) {
            start(Move.RUPTURE, "second cut passed after a hit");
            return;
        }
        if (time < BerengarPose.SERIES_LENGTH) return;
        if (volley) {
            if (chain == combo.steps.size()) {
                pause("ink volley complete");
                return;
            }
            target = nextVolleyTarget(players);
            if (target == null) {
                pause("ink volley lost targets");
                return;
            }
            volleyTargets.add(target.getUUID());
            continueCombo("next volley cycle");
        } else if (rangedSeries() && canLink(Move.DASH, players) && retreat() > .06) {
            start(Move.DASH, "target retreating from ink");
        } else pause("series complete");
    }

    private ServerPlayer nextVolleyTarget(List<ServerPlayer> players) {
        return players.stream().filter(player -> distanceTo(player) <= INK_RANGE + INK_ORIGIN_OFFSET
                        && hasLineOfSight(player))
                .min(Comparator.<ServerPlayer>comparingInt(player -> {
                    int rangePenalty = distanceTo(player) < INK_MINIMUM ? 3 : 0;
                    int repeatPenalty = player == target ? 2 : volleyTargets.contains(player.getUUID()) ? 1 : 0;
                    return rangePenalty + repeatPenalty;
                }).thenComparingDouble(this::distanceTo)).orElse(null);
    }

    private void pursuitReset() {
        if (!hasLineOfSight(target) || distanceTo(target) > DASH_REACH) {
            pause("double pursuit lost its target");
            return;
        }
        face(target.position());
        if (distanceTo(target) >= DASH_MINIMUM) continueCombo("second pursuit dash");
        else if (tickInClip >= PURSUIT_RESET_TICKS || !groundMove(aim.scale(-PURSUIT_RESET_SPEED))) {
            pause("no room for second pursuit dash");
        }
    }

    private void hook(ServerLevel server, List<ServerPlayer> players, float time) {
        if (oldSeconds < HOOK_LOCK && target != null) face(target.position().add(prediction(4, 1.3)));
        if (crossed(time, .31f)) sound("hook_ready", position());
        if (crossed(time, .52f)) sound("hook_swing", position());
        var window = new BerengarCombat.Window(HOOK_OPEN, HOOK_CLOSE);
        if (window.spans(oldSeconds, time)) blades(players, time, window, 0, true);
        if (hooked) {
            if (phaseTwo) inkSplash(server, players, target.position(), HOOK_INK_RADIUS, HOOK_INK_DAMAGE,
                    contacts.getFirst());
            if (combo == Move.DOUBLE_PURSUIT) continueCombo("pursuit hook captured");
            else start(Move.SERIES, "hook captured");
        } else if (crossed(time, HOOK_CLOSE)) {
            if (phaseTwo) {
                Vec3 at = position().add(aim.scale(PULL_RANGE));
                showInkBurst(server, clear(position().add(0, .6, 0), at.add(0, .6, 0)) ? at : position(),
                        HOOK_INK_RADIUS);
            }
            playFrom("hook_miss", HOOK_MISS_REJOIN);
        }
    }

    private void blades(List<ServerPlayer> players, float time, BerengarCombat.Window window, int strike, boolean pull) {
        Set<UUID> hit = contacts.get(strike);
        float from = Math.max(oldSeconds, window.open());
        float to = Math.min(time, window.close());
        int samples = Math.max(1, (int)Math.ceil((to - from) / .008f));
        for (int i = 0; i <= samples; i++) {
            float at = Mth.lerp((float)i / samples, from, to);
            float progress = Mth.clamp((at - oldSeconds) / Math.max(.001f, time - oldSeconds), 0, 1);
            Vec3 origin = sliceOrigin.lerp(position(), progress);
            Matrix4f body = BerengarBladeSweep.frame(origin, Mth.rotLerp(progress, sliceYaw, getYRot()));
            BerengarPose pose = BerengarPose.transition(clip, at, previousClip, previousSeconds);
            for (int blade = 0; blade < BLADES.length; blade++) {
                if (!pull && strike < 2 && strike != blade) continue;
                Matrix4f sword = new Matrix4f(body).mul(pose.transform(BLADES[blade]));
                for (float[] cube : BerengarExport.CUTTING_BOXES[blade]) {
                    for (ServerPlayer player : players) {
                        if (hit.contains(player.getUUID()) || (pull && (hooked
                                || (combo == Move.DOUBLE_PURSUIT && player != target)))) continue;
                        Motion motionSample = motion.get(player.getUUID());
                        Vec3 shift = motionSample == null ? Vec3.ZERO : motionSample.step.scale(progress - 1);
                        AABB box = player.getBoundingBox().move(shift).inflate(pull ? HOOK_TOLERANCE : SLASH_TOLERANCE);
                        Vec3 contact = BerengarBladeSweep.contact(sword, cube, box);
                        if (contact == null || !clear(origin.add(0, 1.3, 0), contact)
                                || !clear(origin.add(0, 1.3, 0), box.getCenter())) continue;
                        float damage = pull ? HOOK_DAMAGE + (phaseTwo ? HOOK_INK_DAMAGE : 0)
                                : combo == Move.DOUBLE_PURSUIT ? PURSUIT_CUT_DAMAGE
                                : strike == 2 ? DOUBLE_DAMAGE : SLASH_DAMAGE;
                        if (!strike(player, damage, hit, origin)) continue;
                        if (!pull) {
                            seriesHits++;
                            landedSlashes |= 1 << strike;
                            sound("blade_hit", player.position());
                        } else if (beginPull(player)) {
                            sound("hook_grab", player.position());
                        }
                    }
                }
            }
        }
    }

    private boolean beginPull(ServerPlayer player) {
        Vec3 direction = horizontal(player.position().subtract(position())).normalize();
        Vec3 endpoint = position().add(direction.scale(Math.min(PULL_RANGE,
                horizontal(player.position().subtract(position())).length())));
        Vec3 path = horizontal(endpoint.subtract(player.position()));
        if (direction.lengthSqr() == 0 || !safePull(player, path)) return false;
        hooked = true;
        target = pulling = player;
        pullDestination = endpoint;
        pullRemaining = PULL_TICKS;
        applyPull(player);
        return true;
    }

    private void tickPull(List<ServerPlayer> players) {
        if (pulling == null) return;
        if (!players.contains(pulling) || pullRemaining <= 0 || pendingLethal) {
            pulling = null;
            return;
        }
        applyPull(pulling);
    }

    private void applyPull(ServerPlayer player) {
        Vec3 path = horizontal(pullDestination.subtract(player.position()));
        Vec3 step = path.normalize().scale(Math.min(PULL_MAX_SPEED, path.length() * .52));
        if (path.lengthSqr() < .045 || !safePull(player, step)) {
            pulling = null;
            return;
        }
        player.setDeltaMovement(step.x, Math.min(.035, player.getDeltaMovement().y), step.z);
        player.hurtMarked = true;
        pullRemaining--;
    }

    private boolean safePull(ServerPlayer player, Vec3 delta) {
        Vec3 end = player.position().add(delta);
        AABB box = player.getBoundingBox().move(delta);
        return encounter.allows(end) && !getBoundingBox().inflate(.12).intersects(box)
                && clear(player.position().add(0, .45, 0), end.add(0, .45, 0))
                && level().noCollision(player, box) && supported(box);
    }

    private Matrix4f swordTransform(String bone, float time) {
        return new Matrix4f().rotateY((float) Math.toRadians(180 - getYRot()))
                .scale(-SCALE / 16, -SCALE / 16, SCALE / 16).translate(0, -24, 0)
                .mul(BerengarPose.transition(clip, time, previousClip, previousSeconds).transform(bone));
    }

    private Vec3 transformPoint(Matrix4f matrix, float x, float y, float z) {
        Vector3f point = matrix.transformPosition(x, y, z, new Vector3f());
        return position().add(point.x, point.y, point.z);
    }

    private void rupture(ServerLevel server, List<ServerPlayer> players, float time) {
        if (oldSeconds < RUPTURE_IMPACT) face(target.position());
        if (time >= .32f && time < .61f) groundMove(aim.scale(.125));
        if (crossed(time, 1.33f)) sound(phaseTwo ? "roar_ink" : "roar", position());
        if (crossed(time, RUPTURE_IMPACT) && supported(getBoundingBox())) {
            sound("rupture_impact", position());
            ruptureVictim = slam(server, players, RUPTURE_RADIUS, RUPTURE_DAMAGE, .88, RUPTURE_INK_RADIUS);
            ring(server, position(), RUPTURE_RADIUS, 55);
            sound("rupture_ring", position());
            Vec3 origin = position().add(0, .55, 0);
            fronts.add(new Front(origin, aim, 3, server.getGameTime(), sequence, FRONT_RANGE, 0, FRONT_DAMAGE, new HashSet<>()));
            sound("rupture_front", origin);
        }
        if (combo == Move.RUPTURE_TRIO) {
            if (time >= RUPTURE_TRIO_LINK) continueCombo(chain == combo.steps.size()
                    ? "rupture trio complete" : "next rupture");
            return;
        }
        if (time >= RUPTURE_LINK && ruptureVictim != null && players.contains(ruptureVictim)) {
            target = ruptureVictim;
            start(Move.LEAP, "rupture hit confirmed");
        } else if (time >= BerengarPose.duration(clip) && fronts.stream().noneMatch(f -> f.kind == 3)) {
            pause("rupture missed");
        }
    }

    private ServerPlayer nearestOpponent(List<ServerPlayer> players) {
        return players.stream().min(Comparator.<ServerPlayer, Boolean>comparing(player -> !hasLineOfSight(player))
                .thenComparingDouble(this::distanceTo)).orElseThrow();
    }

    private void windupStomp(int ticks) {
        stompRetryAt = level().getGameTime() + ticks;
        play("idle");
        sound("run_step", position());
    }

    private void prepareStomp(List<ServerPlayer> players, float time) {
        target = nearestOpponent(players);
        face(target.position());
        double distance = distanceTo(target);
        if (level().getGameTime() < stompRetryAt) {
            // Make room for a visible charge when the last player is still against the body.
            boolean backingUp = distance < STOMP_WINDUP_GAP && groundMove(aim.scale(-WALK_SPEED));
            String stance = backingUp ? "walk" : "idle";
            if (!clip.equals(stance)) play(stance);
            return;
        }
        if (distance <= Move.STOMP.maximum && hasLineOfSight(target)) {
            start(Move.DASH, "stomp rush");
        } else {
            pursue(time, true);
        }
    }

    private void dash(ServerLevel server, List<ServerPlayer> players, float time) {
        boolean stomp = combo == Move.STOMP;
        if (crossed(time, DASH_LAUNCH) && target != null && players.contains(target)) {
            face(target.position().add(prediction(6, 2)));
        }
        if (!dashStopped && time >= DASH_LAUNCH && oldSeconds < DASH_END) {
            double remaining = DASH_CAP - dashTravel;
            double step = Math.min(DASH_SPEED, remaining);
            Vec3 start = position();
            // The smaller checks also stop a charge before it can jump across a narrow player box.
            int slices = 4;
            for (int i = 0; i < slices && step > 0; i++) {
                Vec3 delta = aim.scale(step / slices);
                if (!stomp && target != null && distanceTo(target) <= DASH_STOP_DISTANCE) break;
                AABB body = getBoundingBox().move(delta);
                ServerPlayer contact = players.stream().filter(player -> body.intersects(player.getBoundingBox()))
                        .findFirst().orElse(null);
                if (contact != null) {
                    if (clear(position().add(0, 1, 0), contact.getBoundingBox().getCenter())
                            && strike(contact, DASH_DAMAGE, contacts.getFirst(), position())) {
                        sound("dash_hit", contact.position());
                        if (stomp) stompHits++;
                    }
                    break;
                }
                if (!groundMove(delta)) break;
            }
            double traveled = position().distanceTo(start);
            dashTravel += traveled;
            if (traveled + .01 < step || dashTravel >= DASH_CAP - .01) {
                dashStopped = true;
                dashStoppedAt = level().getGameTime();
            }
        }
        boolean settled = dashStopped && level().getGameTime() > dashStoppedAt;
        if (time < DASH_END && !settled) return;
        if (phaseTwo) inkSplash(server, players, position(), DASH_INK_RADIUS,
                !stomp && dashTravel > 0 ? DASH_INK_DAMAGE : 0, contacts.getFirst());
        if (stomp) {
            if (stompHits >= STOMP_HITS) pause("stomp complete");
            else windupStomp(STOMP_RETRY);
            return;
        }
        boolean hookReach = combo == Move.DOUBLE_PURSUIT
                ? Move.HOOK.inRange(distanceTo(target)) && hasLineOfSight(target)
                : canLink(Move.HOOK, players);
        if (dashTravel < DASH_MIN_TRAVEL || !hookReach) pause("dash ended out of hook range");
        else if (combo == Move.DOUBLE_PURSUIT) continueCombo("pursuit dash reached hook range");
        else start(Move.HOOK, "dash reached hook range");
    }

    private boolean lockCombatJump(List<ServerPlayer> players, float time) {
        if (target == null || !players.contains(target) || !hasLineOfSight(target))
            return combo == Move.DOMINATION && prepareJump(position());
        int preparation = (int)Math.ceil((BerengarPose.duration("leap_start") - time) * 20 / clipRate(time));
        int travel = flightTicks(distanceTo(target));
        // Include most of the remaining commitment time while keeping a readable lead cap.
        Vec3 wanted = target.position().add(prediction(preparation + travel + 2, MAX_TARGET_LEAD));
        Vec3 projected = horizontal(wanted.subtract(position()));
        Vec3 lateral = new Vec3(-projected.z, 0, projected.x).normalize();
        for (Vec3 candidate : List.of(wanted, wanted.add(lateral.scale(1.6)), wanted.subtract(lateral.scale(1.6)),
                position().add(projected.scale(.75)))) {
            if (prepareJump(candidate)) {
                face(jumpTo);
                return true;
            }
        }
        return combo == Move.DOMINATION && prepareJump(position());
    }

    private boolean prepareJump(Vec3 wanted) {
        Vec3 origin = position();
        Vec3 distance = horizontal(wanted.subtract(origin));
        double length = Math.min(LEAP_REACH, distance.length());
        Vec3 endpoint = origin.add(distance.normalize().scale(length));
        if (intro && encounter.elevatedEntrance()) {
            if (distance.length() > LEAP_REACH) return false;
            endpoint = wanted;
        }
        int ticks = intro ? Mth.clamp((int)(13 + length * .74), 14, 25) : flightTicks(length);
        if ((length < 1.8 && combo != Move.DOMINATION) || !encounter.allows(endpoint)
                || !supported(getBoundingBox().move(endpoint.subtract(origin)))) return false;
        for (int tick = 1; tick <= ticks * 2; tick++) {
            Vec3 step = jumpPosition(origin, endpoint, tick / (ticks * 2.0));
            if (!encounter.allows(step) || !level().noCollision(this, getBoundingBox().move(step.subtract(origin))))
                return false;
        }
        jumpTo = endpoint;
        jumpTicks = ticks;
        return true;
    }

    private int flightTicks(double length) {
        return combo == Move.DOMINATION ? BerengarCombat.jumpTicks(length, chain) : BerengarCombat.jumpTicks(length);
    }

    private Vec3 jumpPosition(Vec3 from, Vec3 to, double progress) {
        if (!intro) return BerengarCombat.combatArc(from, to, progress);
        if (!encounter.elevatedEntrance()) return BerengarCombat.arc(from, to, progress);
        // Clear the edge with the entire collision box before starting the descent.
        double y = from.y + Math.sin(Math.PI * progress) * 2 + (to.y - from.y) * progress * progress * progress;
        Vec3 horizontal = from.lerp(to, progress);
        return new Vec3(horizontal.x, y, horizontal.z);
    }

    private void fly() {
        if (jumpTo == null) {
            if (supported(getBoundingBox())) play("leap_land");
            return;
        }
        jumpTick++;
        Vec3 next = jumpPosition(jumpFrom, jumpTo, Math.min(1, jumpTick / (double) jumpTicks));
        if (jumpTick == jumpTicks / 2) sound("leap_air", position());
        boolean moved = moveBody(next.subtract(position()), false);
        if (!moved || jumpTick >= jumpTicks) {
            setNoGravity(false);
            setDeltaMovement(Vec3.ZERO);
            if (intro || supported(getBoundingBox())) play("leap_land");
            else jumpTo = null;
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
        return player.hurt(source, PantheonCombat.modeFor(this).attackDamage(damage)) && player.getHealth() + player.getAbsorptionAmount() < health;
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

    private ServerPlayer slam(ServerLevel server, List<ServerPlayer> players, double radius, float damage,
                              double impulse, float inkRadius) {
        if (phaseTwo) showInkBurst(server, position(), inkRadius);
        ServerPlayer victim = null;
        Set<UUID> hit = contacts.getFirst();
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(position());
            double range = offset.horizontalDistanceSqr();
            boolean physical = range <= radius * radius;
            boolean ink = phaseTwo && range <= inkRadius * inkRadius;
            if (Math.abs(offset.y) > 2 || !(physical || ink)
                    || !clear(position().add(0, .7, 0), player.getBoundingBox().getCenter())) continue;
            if (!strike(player, (physical ? damage : 0) + (ink ? SLAM_INK_DAMAGE : 0), hit, position())) continue;
            if (physical) {
                Vec3 away = horizontal(offset).normalize().scale(impulse);
                player.push(away.x, .19, away.z);
                player.hurtMarked = true;
            }
            if (victim == null || distanceTo(player) < distanceTo(victim)) victim = player;
            if (clip.equals("rupture")) lastWaveHit.put(player.getUUID(), server.getGameTime());
        }
        return victim;
    }

    private void showInkBurst(ServerLevel server, Vec3 at, float radius) {
        inkBursts.add(new InkBurst(at, radius, server.getGameTime()));
        ring(server, at, radius, 32);
        sound("empower_burst", at);
    }

    private void inkSplash(ServerLevel server, List<ServerPlayer> players, Vec3 at, float radius,
                           float damage, Set<UUID> hits) {
        showInkBurst(server, at, radius);
        if (damage <= 0) return;
        for (ServerPlayer player : players) {
            Vec3 offset = player.position().subtract(at);
            if (Math.abs(offset.y) <= 1.6 && offset.horizontalDistanceSqr() <= radius * radius
                    && clear(at.add(0, .5, 0), player.getBoundingBox().getCenter())) {
                strike(player, damage, hits, at);
            }
        }
    }

    private void tickFronts(ServerLevel server, List<ServerPlayer> players) {
        long now = server.getGameTime();
        fronts.removeIf(front -> {
            boolean slam = front.kind == 3;
            double speed = slam ? FRONT_SPEED : INK_SPEED;
            double range = front.range;
            double distance = (now - front.start) * speed;
            if (distance > range) return true;
            Vec3 edge = front.origin.add(front.direction.scale(distance));
            Vec3 side = new Vec3(-front.direction.z, 0, front.direction.x);
            if (!clear(front.origin, edge)) return true;
            double width = slam ? FRONT_WIDTH : BerengarCombat.inkWidth(front.kind, distance / range);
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
                if (along < front.minimumAlong || !BerengarCombat.frontContact(distance, speed, width, slam ? 1.15 : INK_HEIGHT,
                        along, offset.dot(side), offset.y) || !clear(front.origin, at)) continue;
                if (slam && now - lastWaveHit.getOrDefault(player.getUUID(), -100L) < 10) continue;
                if (strike(player, front.damage, front.hits, edge.subtract(front.direction))) {
                    sound(slam ? "rupture_hit" : "ink_hit", at);
                    if (slam) {
                        lastWaveHit.put(player.getUUID(), now);
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0), this);
                        if (clip.equals("rupture") && sequence == front.cast && ruptureVictim == null) ruptureVictim = player;
                    }
                }
            }
            return false;
        });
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
        state.putFloat("time", clipTime());
        state.putFloat("rate", clipRate(clipTime()));
        state.putLong("sequence", sequence);
        state.putBoolean("phaseTwo", phaseTwo);
        entityData.set(STATE, state);
        var effects = new CompoundTag();
        long age = server.getGameTime() - burstTick;
        if (burstOrigin != null && age < 28) {
            vec(effects, "burst", burstOrigin);
            effects.putInt("burstAge", (int) age);
        }
        inkBursts.removeIf(burst -> !fighting || server.getGameTime() - burst.start >= 28);
        var bursts = new net.minecraft.nbt.ListTag();
        for (InkBurst burst : inkBursts) {
            var tag = new CompoundTag();
            vec(tag, "origin", burst.origin);
            tag.putFloat("radius", burst.radius);
            tag.putInt("ticks", (int)(server.getGameTime() - burst.start));
            bursts.add(tag);
        }
        effects.put("slams", bursts);
        var slash = new net.minecraft.nbt.ListTag();
        for (Front front : fronts) {
            if (front.kind == 3) continue;
            var tag = new CompoundTag();
            vec(tag, "origin", front.origin);
            vec(tag, "direction", front.direction);
            tag.putInt("kind", front.kind);
            tag.putDouble("range", front.range);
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
