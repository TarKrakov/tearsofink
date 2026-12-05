package com.tarkrakov.tearsofink.entity.azatoth;

import static com.tarkrakov.tearsofink.entity.azatoth.AzatothTuning.*;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.ModMobs;
import com.tarkrakov.tearsofink.pantheon.AzatothMusic;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.pantheon.BossAscensionAura;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class AzatothEntity extends Mob implements TrialBoss, Enemy {
    private static final EntityDataAccessor<Integer> ASCENSION_AURA =
            SynchedEntityData.defineId(AzatothEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<CompoundTag> STATE =
            SynchedEntityData.defineId(AzatothEntity.class, EntityDataSerializers.COMPOUND_TAG);
    private enum Phase { WAIT, P1, ASCENSION, AIR, LANDING, P2, FINALE, COMPLETE }

    private final ServerBossEvent bar = new ServerBossEvent(Component.translatable("entity.tears-of-ink.azatoth"),
            BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.PROGRESS);
    private final AzatothCombat combat = new AzatothCombat(this);
    private final Map<UUID, AzatothCrystal> crystals = new LinkedHashMap<>();
    private final Map<UUID, Float> threat = new HashMap<>();
    private final AzatothPlayback playback = new AzatothPlayback();
    private Phase phase = Phase.WAIT;
    private int group = 1, elapsed, sinceTarget, hurtSound, idleSound, sequence, snaps;
    private float clipRate = 1, strafeSide = 1;
    private int clientSnap;
    private String clip = "";
    private float baseTime, walk, hover, blend;
    private boolean takingDamage, pendingAscension, pendingFinale;
    private ServerPlayer target;
    private Vec3 anchor, glide = Vec3.ZERO, portal, snapAt;
    private AzatothPose.Staff releasedStaff;

    public AzatothEntity(EntityType<? extends Mob> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setNoAi(true);
        setPersistenceRequired();
        skipDropExperience();
    }

    public static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.ARMOR, 4).add(Attributes.ARMOR_TOUGHNESS, 2)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.FOLLOW_RANGE, 60)
                .add(Attributes.MOVEMENT_SPEED, 0);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ASCENSION_AURA, 0);
        builder.define(STATE, new CompoundTag());
    }

    @Override public boolean isPushable() { return false; }
    @Override public boolean removeWhenFarAway(double distance) { return false; }

    @Override public void beginFight(int players) {
        if (phase != Phase.WAIT) return;
        group = Math.max(1, players);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(PantheonCombat.modeFor(this).bossHealth(health(group)));
        setHealth(getMaxHealth());
        phase = Phase.P1;
        combat.recover(14);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (!groundVulnerable() || !(source.getEntity() instanceof ServerPlayer player)
                || !PantheonCombat.opponents(this).contains(player)) return false;
        float before = getHealth();
        takingDamage = true;
        try {
            return super.hurt(source, amount);
        } finally {
            takingDamage = false;
            if (getHealth() < before) {
                threat.merge(player.getUUID(), before - getHealth(), (a, b) -> Math.min(60, a + b));
                if (!pendingAscension && !pendingFinale && tickCount >= hurtSound) {
                    sound("hurt", position());
                    hurtSound = tickCount + 18;
                }
            }
        }
    }

    private boolean groundVulnerable() {
        return (phase == Phase.P1 || phase == Phase.P2) && !pendingAscension && !pendingFinale;
    }

    @Override public void setHealth(float value) {
        if (takingDamage && phase == Phase.P1 && value <= getMaxHealth() * THRESHOLD) {
            value = getMaxHealth() * THRESHOLD;
            pendingAscension = true;
        } else if (takingDamage && phase == Phase.P2 && value <= 0) {
            value = 1;
            pendingFinale = true;
        }
        super.setHealth(value);
    }

    @Override public boolean lethalPending() { return pendingFinale; }
    @Override public boolean finaleComplete() { return phase == Phase.COMPLETE; }

    public AzatothMusic.Stage musicStage() {
        return switch (phase) {
            case WAIT, COMPLETE -> AzatothMusic.Stage.OFF;
            case P1 -> AzatothMusic.Stage.FIRST;
            case ASCENSION, AIR -> AzatothMusic.Stage.AIR;
            case LANDING, P2 -> AzatothMusic.Stage.SECOND;
            case FINALE -> AzatothMusic.Stage.FINALE;
        };
    }

    @Override public void beginFinale() {
        if (!pendingFinale || phase != Phase.P2) return;
        pendingFinale = false;
        phase = Phase.FINALE;
        combat.clear();
        clearCrystals();
        setInvulnerable(true);
        bar.setProgress(0);
        if (target != null) turn(target.position(), 180);
        portal = portalSite();
        if (portal == null) {
            TearsOfInk.LOGGER.warn("Azatoth {} cannot place a safe exit portal", getUUID());
        }
        play("applause");
    }

    @Override public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            bar.removeAllPlayers();
            clearCrystals();
            combat.clear();
        }
        super.remove(reason);
    }

    @Override public String combatStatus() {
        return "Azatoth " + phase + " / " + clip + " / seq=" + sequence + " / tick=" + elapsed
                + " / hp=" + getHealth() + " / crystals=" + crystals.size() + " / " + combat.status();
    }

    public static List<String> diagnostics() { return AzatothCombat.diagnostics(); }
    public boolean diagnose(String move) {
        return (phase == Phase.P1 || phase == Phase.P2 || phase == Phase.AIR) && !pendingFinale && !pendingAscension
                && clip.isEmpty() && target != null && combat.diagnose(move, target, PantheonCombat.opponents(this));
    }

    @Override public int ascensionAuraStage() { return entityData.get(ASCENSION_AURA); }

    @Override public void setAscensionAuraStage(int stage) {
        if (!level().isClientSide) entityData.set(ASCENSION_AURA, Mth.clamp(stage, 0, 3));
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            CompoundTag state = entityData.get(STATE);
            int snap = state.getInt("snap");
            if (clientSnap != snap && state.contains("snap_at")) {
                Vec3 at = AzatothPlayback.read(state, "snap_at");
                super.lerpTo(at.x, at.y, at.z, getYRot(), getXRot(), 0);
                setPos(at);
                xOld = xo = at.x;
                yOld = yo = at.y;
                zOld = zo = at.z;
                clientSnap = snap;
            }
            playback.advance(state);
            BossAscensionAura.particles(this, ascensionAuraStage(),
                    1 - state.getFloat("fade"));
            return;
        }
        setDeltaMovement(Vec3.ZERO);
        baseTime += .05f;
        List<ServerPlayer> players = PantheonCombat.opponents(this);
        if (phase == Phase.P1 || phase == Phase.AIR || phase == Phase.P2)
            refreshTarget(players);
        if (pendingAscension) {
            pendingAscension = false;
            combat.clear();
            phase = Phase.ASCENSION;
            anchor = position();
            glide = Vec3.ZERO;
            play("ascension");
            sound("ascend", position());
        }

        // Boss movement is entirely authored by this tick, never by vanilla goals or fluid gravity.
        if (phase == Phase.WAIT) {
            moveSafely(position().with(Direction.Axis.Y, FLOOR + LOW_HEIGHT));
        } else if (phase == Phase.FINALE) {
            tickFinale();
        } else if (phase != Phase.COMPLETE && !pendingFinale) {
            tickFight(players);
        }
        if (isRemoved()) return;
        bar.setProgress(phase == Phase.FINALE || phase == Phase.COMPLETE ? 0 : getHealth() / getMaxHealth());
        hover = Mth.approach(hover, phase == Phase.AIR || phase == Phase.ASCENSION && elapsed > 70 ? 1 : 0, .25f);
        publish();
    }

    private void refreshTarget(List<ServerPlayer> players) {
        ServerPlayer comboTarget = combat.patternTarget();
        if (comboTarget != null && players.contains(comboTarget)) {
            target = comboTarget;
            return;
        }
        if (!clip.isEmpty()) {
            if (target != null && !players.contains(target)) {
                target = null;
                sinceTarget = 0;
            }
            return;
        }
        if (target != null && players.contains(target) && tickCount < sinceTarget) return;
        ServerPlayer old = target;
        target = players.stream().min(Comparator.comparingDouble(player -> {
            double visibility = hasLineOfSight(player) ? 0 : 14;
            double recent = player == old && players.size() > 1 ? 7 : 0;
            return position().distanceTo(player.position()) + visibility + recent
                    - threat.getOrDefault(player.getUUID(), 0f) * .12;
        })).orElse(null);
        threat.replaceAll((id, damage) -> damage * .55f);
        sinceTarget = tickCount + 85;
    }

    private void tickFight(List<ServerPlayer> players) {
        float before = seconds();
        if (!clip.isEmpty()) elapsed++;
        float time = seconds();
        String active = clip;
        switch (phase) {
            case ASCENSION -> {
                double height = Mth.lerp(AzatothPose.smooth(time / 3.75f), anchor.y, FLOOR + HIGH_HEIGHT);
                if (!moveSafely(anchor.with(Direction.Axis.Y, height))) {
                    if (elapsed < 6) anchor = position();
                    else { fail("blocked ascension"); return; }
                }
                if (crossed(before, time, CRYSTALS) && !spawnCrystals(players)) { fail("blocked crystal sites"); return; }
                if (crossed(before, time, CIRCLES)) sound("circles", position());
                if (time >= CIRCLES) combat.tickAscent(players);
                if (isRemoved()) return;
                if (time >= 4) {
                    if (crystals.isEmpty()) beginLanding();
                    else {
                        phase = Phase.AIR;
                        play("");
                        combat.recover(4);
                    }
                }
            }
            case LANDING -> {
                double height = Mth.lerp(AzatothPose.smooth(time / 3.7f), anchor.y, FLOOR + LOW_HEIGHT);
                if (!moveSafely(anchor.with(Direction.Axis.Y, height))) { fail("blocked landing"); return; }
                if (time >= 4) {
                    phase = Phase.P2;
                    strafeSide = getRandom().nextBoolean() ? 1 : -1;
                    play("");
                    combat.beginSecond();
                }
            }
            case AIR, P1, P2 -> {
                if (phase == Phase.AIR && crystals.values().stream().anyMatch(crystal -> !crystal.isAlive()
                        || server().getEntity(crystal.getUUID()) != crystal)) { fail("lost crystal"); return; }
                moveLow();
                combat.tick(players, target, active, before, time);
            }
            default -> {}
        }
        if (phase == Phase.P1 && attacksAllowed() && clip.isEmpty() && tickCount >= idleSound) {
            sound("cloth", position());
            idleSound = tickCount + 115 + getRandom().nextInt(80);
        }
    }

    private void moveLow() {
        boolean allowed = (phase == Phase.P1 || second()) && !combat.holdsPosition() && target != null;
        double speed = second() ? SECOND_SPEED : SPEED;
        Vec3 desire = Vec3.ZERO;
        if (allowed && (second() || combat.mayApproach())) {
            Vec3 delta = target.position().subtract(position()).multiply(1, 0, 1);
            double distance = delta.length();
            Vec3 toward = distance < .05 ? forward() : delta.normalize();
            if (second()) {
                double radial = Mth.clamp((distance - 10.5) / 8, -.85, .95);
                double lateral = Math.abs(radial) > .65 ? .48 : .88;
                desire = toward.scale(radial).add(toward.yRot(strafeSide * Mth.HALF_PI).scale(lateral));
                if (desire.lengthSqr() > 1) desire = desire.normalize();
                desire = desire.scale(clip.isEmpty() ? speed : speed * .74);
            } else if (distance > 8) desire = toward.scale(speed);
            else if (distance > 5 && !clip.isEmpty()) desire = toward.yRot(.65f).scale(speed * .46);
        }
        glide = allowed ? glide.lerp(desire, .32) : Vec3.ZERO;
        if (glide.lengthSqr() > .0001 && !moveSafely(position().add(glide))) {
            glide = Vec3.ZERO;
            if (second()) strafeSide = -strafeSide;
        }
        walk = Mth.approach(walk, (float) Math.min(1, glide.length() / (speed * .55)), .25f);
        if (target != null && combat.mayTurn()) turn(target.position(), phase == Phase.P2 ? 10 : 8);
    }

    boolean canStand(Vec3 at) {
        if (!PantheonCombat.canMoveAzatoth(this, at) || level().getBlockCollisions(this,
                getDimensions(getPose()).makeBoundingBox(at)).iterator().hasNext()) return false;
        BlockPos floor = BlockPos.containing(at.x, FLOOR - .01, at.z);
        return level().getBlockState(floor).isFaceSturdy(level(), floor, Direction.UP)
                && level().getFluidState(BlockPos.containing(at)).isEmpty();
    }

    boolean moveSafely(Vec3 at) {
        if (!canStand(at)) return false;
        setPos(at);
        return true;
    }

    void snap(Vec3 at) {
        teleportTo(at.x, at.y, at.z);
        snapAt = at;
        snaps++;
    }

    boolean clearTravel(Vec3 from, Vec3 to) {
        int count = Math.max(1, (int) Math.ceil(from.distanceTo(to) / .32));
        for (int i = 1; i <= count; i++) if (!canStand(from.lerp(to, (double) i / count))) return false;
        return true;
    }

    void turn(Vec3 at, float maxTurn) {
        Vec3 d = at.subtract(position());
        if (d.horizontalDistanceSqr() < 1e-5) return;
        float desired = (float) (Math.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        setYRot(Mth.approachDegrees(getYRot(), desired, maxTurn));
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    Vec3 forward() { return Vec3.directionFromRotation(0, getYRot()); }
    ServerLevel server() { return (ServerLevel) level(); }
    int group() { return group; }
    boolean attacksAllowed() {
        return !isRemoved() && !pendingAscension && !pendingFinale
                && (phase == Phase.P1 || phase == Phase.AIR || phase == Phase.P2);
    }
    boolean hazardsAllowed() { return attacksAllowed() || !isRemoved() && phase == Phase.ASCENSION; }
    boolean airPressure() { return phase == Phase.ASCENSION || phase == Phase.AIR; }
    boolean air() { return phase == Phase.AIR; }
    boolean second() { return phase == Phase.P2; }
    float seconds() { return elapsed * clipRate / 20f; }

    void play(String next) { play(next, 1); }

    void play(String next, float rate) {
        clip = next;
        elapsed = 0;
        clipRate = rate;
        sequence++;
    }

    AzatothPose pose(float time) { return AzatothPose.compose(baseTime, walk, hover, clip, time); }
    void sound(String cue, Vec3 at) { AzatothSounds.play(server(), cue, at, random); }

    private boolean spawnCrystals(List<ServerPlayer> players) {
        List<Vec3> sites = new ArrayList<>();
        Vec3 center = new Vec3(1.5, FLOOR, 86.5);
        for (int x : new int[]{-1, 1}) for (int z : new int[]{-1, 1}) {
            Vec3 found = null;
            for (int offset : new int[]{7, 9, 6, 11}) {
                Vec3 at = center.add(x * offset, 0, z * offset);
                if (canStand(at) && players.stream().noneMatch(p -> p.distanceToSqr(at) < 2.25)) {
                    found = at;
                    break;
                }
            }
            if (found == null) return false;
            sites.add(found);
        }
        for (Vec3 at : sites) {
            AzatothCrystal crystal = ModMobs.AZATOTH_CRYSTAL.create(server());
            if (crystal == null) return false;
            crystal.bind(this, group);
            crystal.setPos(at);
            if (!PantheonCombat.ownCrystal(this, crystal) || !server().addFreshEntity(crystal)) return false;
            crystals.put(crystal.getUUID(), crystal);
            sound("crystal_form", at);
        }
        return true;
    }

    boolean hasCrystal(AzatothCrystal crystal) {
        return (phase == Phase.ASCENSION || phase == Phase.AIR) && crystals.get(crystal.getUUID()) == crystal;
    }

    void crystalBroken(AzatothCrystal crystal) {
        if (!crystals.remove(crystal.getUUID(), crystal)) return;
        if (phase == Phase.AIR && crystals.isEmpty()) beginLanding();
    }

    private void beginLanding() {
        combat.clear();
        phase = Phase.LANDING;
        anchor = position();
        play("landing");
        sound("descend", position());
    }

    private void clearCrystals() {
        for (AzatothCrystal crystal : crystals.values()) crystal.discard();
        crystals.clear();
    }

    private void fail(String reason) {
        TearsOfInk.LOGGER.warn("Azatoth {} {}: {}", getUUID(), combatStatus(), reason);
        discard(); // The Sanctuary ends the trial as failed and restores the owned scene.
    }

    private Vec3 portalSite() {
        for (float angle : new float[]{90, -90, 180, 45, -45, 0}) {
            Vec3 direction = forward().yRot(angle * Mth.DEG_TO_RAD);
            for (double distance : new double[]{4.5, 3.5, 2.5}) {
                Vec3 at = position().add(direction.scale(distance));
                if (clearTravel(position(), at.add(direction.scale(.7)))) return at;
            }
        }
        return null;
    }

    private void tickFinale() {
        float before = seconds();
        elapsed++;
        float time = seconds();
        switch (clip) {
            case "applause" -> {
                if (crossed(before, time, AzatothFinale.RELEASE))
                    releasedStaff = pose(AzatothFinale.RELEASE).staffFrame(position(), getYRot());
                for (float mark : AzatothFinale.CLAPS) {
                    if (crossed(before, time, mark))
                        sound("clap", pose(mark).palmAverage(position(), getYRot()));
                }
                if (time >= AzatothPose.length("applause")) {
                    releasedStaff = null;
                    play("cast_void");
                }
            }
            case "cast_void" -> {
                if (crossed(before, time, VOID) && portal != null) sound("portal_open", portal);
                if (time >= AzatothPose.length("cast_void")) {
                    anchor = position();
                    if (portal != null) sound("portal_leave", position());
                    play("");
                }
            }
            default -> {
                if (portal == null) {
                    phase = Phase.COMPLETE;
                    return;
                }
                Vec3 direction = portal.subtract(anchor).normalize();
                turn(portal, 9);
                double distance = anchor.distanceTo(portal);
                double step = (distance + .7) * AzatothPose.smooth(elapsed / 33f);
                moveSafely(anchor.add(direction.scale(step)));
                walk = Mth.approach(walk, 1, .2f);
                blend = (float) Mth.clamp((position().subtract(portal).dot(direction) + .35) / .9, 0, 1);
                if (elapsed >= 33) {
                    sound("portal_close", portal);
                    phase = Phase.COMPLETE;
                    portal = null;
                }
            }
        }
    }

    private void publish() {
        CompoundTag tag = combat.snapshot();
        tag.putString("clip", clip);
        tag.putString("phase", phase.name());
        tag.putInt("sequence", sequence);
        tag.putInt("tick", elapsed);
        tag.putFloat("rate", clipRate);
        tag.putFloat("base", baseTime);
        tag.putFloat("walk", walk);
        tag.putFloat("hover", hover);
        tag.putFloat("fade", blend);
        tag.putInt("snap", snaps);
        if (snapAt != null) AzatothPlayback.write(tag, "snap_at", snapAt);
        tag.putInt("clock", tickCount);
        if (portal != null && phase == Phase.FINALE && (clip.isEmpty() || clip.equals("cast_void") && seconds() >= VOID)) {
            AzatothPlayback.write(tag, "portal", portal);
            Vec3 from = anchor != null && clip.isEmpty() ? anchor : position();
            AzatothPlayback.write(tag, "portal_normal", portal.subtract(from).horizontalDistanceSqr() > .01
                    ? portal.subtract(from).normalize() : forward());
        }
        if (releasedStaff != null) releasedStaff.write(tag);
        var links = new net.minecraft.nbt.ListTag();
        crystals.values().forEach(crystal -> {
            CompoundTag link = new CompoundTag();
            AzatothPlayback.write(link, "at", crystal.position().add(0, 1.15, 0));
            links.add(link);
        });
        tag.put("links", links);
        entityData.set(STATE, tag);
    }

    public AzatothPlayback.Frame visualFrame() { return playback.frame(); }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }
}
