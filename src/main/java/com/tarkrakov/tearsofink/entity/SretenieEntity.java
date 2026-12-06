package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.item.ModItems;
import com.tarkrakov.tearsofink.sound.ModSounds;
import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

import static com.tarkrakov.tearsofink.entity.SretenieClip.*;

public final class SretenieEntity extends PathfinderMob {
    public static final float WIDTH = 2.45f;
    public static final float HEIGHT = 4.10f;
    public static final float HEALTH = 156;
    private static final double NOTICE_RADIUS = 12;
    private static final double TRUST_RADIUS = 6.25;
    private static final double LEASH_RADIUS = 46;
    static final double SMASH_RADIUS = 4.0;
    static final double SMASH_FORWARD = 8.0;
    static final float SCREAM_DAMAGE = 5.0f;
    private static final EntityDataAccessor<Long> PLAYING =
            SynchedEntityData.defineId(SretenieEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> PREVIOUS =
            SynchedEntityData.defineId(SretenieEntity.class, EntityDataSerializers.LONG);

    private UUID visitor;
    private ServerPlayer aggressor;
    private Vec3 provokedAt;
    private int unseen;
    private long nextAttack;
    private long nextMove;
    private long nextEncounter;
    private long nextAmbient;
    private long nextWarning;
    private boolean passedCue;
    private boolean usedOpeningScream;
    private boolean rightSweep;
    private float attackYaw;
    private int roadId = -1;
    private long rehearsalUntil;

    public SretenieEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder attributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, .205)
                .add(Attributes.ATTACK_DAMAGE, 13)
                .add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, .80)
                .add(Attributes.STEP_HEIGHT, 1.0);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new GroundPathNavigation(this, level) {
            @Override
            protected void followThePath() {
                Vec3 feet = getTempMobPos();
                Vec3 next = path.getNextEntityPos(mob);
                if (Math.abs(feet.x - next.x) < .75 && Math.abs(feet.z - next.z) < .75 && Math.abs(feet.y - next.y) < 1)
                    path.advance();
                doStuckDetection(feet);
            }
        };
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(PLAYING, 0L);
        builder.define(PREVIOUS, 0L);
    }

    public SretenieClip clip() { return SretenieClip.decode(entityData.get(PLAYING)); }
    public long clipStart() { return entityData.get(PLAYING) >>> 4; }
    public SretenieClip previousClip() { return SretenieClip.decode(entityData.get(PREVIOUS)); }
    public long previousTicks() { return entityData.get(PREVIOUS) >>> 4; }

    private long now() { return level().getGameTime(); }
    int clipAge() { return (int) Math.clamp(now() - clipStart(), 0, 120_000); }

    void play(SretenieClip next) { play(next, 0); }

    private void play(SretenieClip next, int initialTick) {
        if (clip() == next && entityData.get(PLAYING) != 0) return;
        entityData.set(PREVIOUS, ((long) clipAge() << 4) | clip().ordinal());
        entityData.set(PLAYING, (Math.max(0, now() - initialTick) << 4) | next.ordinal());
        passedCue = false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("SretenieNextEncounter", nextEncounter);
        tag.putLong("SretenieNextAttack", nextAttack);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        nextEncounter = tag.getLong("SretenieNextEncounter");
        nextAttack = tag.getLong("SretenieNextAttack");
        // An encounter is always live, with a specific nearby player. With no
        // live target after NBT load it starts from the neutral rest pose.
        if (getHealth() <= 0) play(DEATH);
    }

    @Override
    public void tick() {
        if (isAlive() && level() instanceof ServerLevel server && !LoadedFaunaTerrain.canTick(server, this)) {
            stopWalking();
            return;
        }
        super.tick();
        if (!(level() instanceof ServerLevel level) || !isAlive() || isNoAi()) return;
        if (rehearsalUntil != 0 && now() >= rehearsalUntil) {
            discard();
            return;
        }
        if (entityData.get(PLAYING) == 0) play(IDLE);
        if (isInWater()) {
            abandonScene();
            calmDown();
            return;
        }
        SretenieClip state = clip();
        int elapsed = clipAge();
        if (visitor != null) {
            tickScene(level, state, elapsed);
        } else if (aggressor != null) {
            tickFight(level, state, elapsed);
        } else if (state == STAND_UP || state == HURT || state == HOWL) {
            if (state == HOWL && takeCue(state, elapsed)) {
                level.playSound(null, getX(), getY() + 2.7, getZ(), ModSounds.SRETENIE_HOWL, SoundSource.NEUTRAL, .86f, 1);
            }
            if (elapsed >= state.duration) play(IDLE);
        } else {
            tickWandering(level);
        }
    }

    @Override
    public void move(MoverType type, Vec3 motion) {
        if (level() instanceof ServerLevel server && motion.horizontalDistanceSqr() > 1e-6) {
            AABB body = getBoundingBox();
            AABB destination = body.move(motion.x, 0, motion.z);
            InkLandsLayout layout = InkLandsLayout.of(server);
            if (!LoadedFaunaTerrain.loaded(server, destination, 2)
                    || !SretenieProtection.passable(server, layout, destination)
                    && SretenieProtection.passable(server, layout, body)) {
                stopWalking();
                motion = new Vec3(0, motion.y, 0);
            }
        }
        super.move(type, motion);
    }

    private void tickWandering(ServerLevel level) {
        long time = now();
        if (time >= nextEncounter && tickCount % 8 == 0) {
            ServerPlayer candidate = null;
            double distance = NOTICE_RADIUS * NOTICE_RADIUS;
            for (ServerPlayer player : level.players()) {
                double d = distanceToSqr(player);
                if (d < distance && validVisitor(player, NOTICE_RADIUS) && hasLineOfSight(player)
                        && (roadId < 0 || SretenieGifts.eligible(player, roadId))) {
                    candidate = player;
                    distance = d;
                }
            }
            if (candidate != null) {
                visitor = candidate.getUUID();
                stopWalking();
                play(NOTICE);
                return;
            }
        }
        boolean walking = !getNavigation().isDone() && getDeltaMovement().horizontalDistanceSqr() > .00018;
        if (walking) updateStep(WALK);
        else if (clip() != IDLE) play(IDLE);
        if (time >= nextAmbient) {
            nextAmbient = time + 280 + random.nextInt(260);
            if (tickCount > 30) playSound(random.nextInt(4) == 0 ? ModSounds.SRETENIE_MOAN : ModSounds.SRETENIE_BREATH,
                    .40f, .95f + random.nextFloat() * .1f);
        }
    }

    private boolean validVisitor(ServerPlayer player, double distance) {
        return player != null && player.isAlive() && !player.isSpectator() && player.level() == level()
                && distanceToSqr(player) <= distance * distance;
    }

    private void tickScene(ServerLevel level, SretenieClip state, int elapsed) {
        ServerPlayer player = level.getServer().getPlayerList().getPlayer(visitor);
        double radius = state == NOTICE ? NOTICE_RADIUS + 1 : TRUST_RADIUS + 1.5;
        if (!validVisitor(player, radius) || Math.abs(player.getY() - getY()) > 3.0
                || !hasLineOfSight(player)) {
            abandonScene();
            return;
        }
        turnTo(player, state == NOTICE ? 4 : 1.8f);
        switch (state) {
            case NOTICE -> {
                if (elapsed >= state.duration) {
                    if (distanceToSqr(player) <= TRUST_RADIUS * TRUST_RADIUS && onGround()) play(SIT_DOWN);
                    else abandonScene();
                }
            }
            case SIT_DOWN -> {
                if (elapsed >= state.duration) play(SEATED_IDLE);
            }
            case SEATED_IDLE -> {
                if (elapsed >= state.duration) play(OFFER);
            }
            case OFFER -> {
                if (takeCue(state, elapsed) && distanceToSqr(player) <= (TRUST_RADIUS + .65) * (TRUST_RADIUS + .65)
                        && roadId >= 0 && SretenieGifts.offer(player, roadId)) showGift(level);
                if (elapsed >= state.duration) {
                    visitor = null;
                    nextEncounter = rehearsalUntil != 0 ? rehearsalUntil : now() + 100;
                    play(STAND_UP);
                }
            }
            default -> abandonScene();
        }
    }

    private void abandonScene() {
        if (visitor == null) return;
        visitor = null;
        nextEncounter = rehearsalUntil != 0 ? rehearsalUntil : now() + 180;
        SretenieClip state = clip();
        if (state == NOTICE) play(IDLE);
        else if (state == SIT_DOWN) play(STAND_UP, STAND_UP.duration - Math.min(clipAge(), SIT_DOWN.duration));
        else play(STAND_UP);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof SretenieEntity || !SretenieProtection.allowDamage(this, source)) return false;
        float before = getHealth() + getAbsorptionAmount();
        boolean applied = super.hurt(source, amount);
        if (!(level() instanceof ServerLevel level) || !isAlive() || !applied
                || getHealth() + getAbsorptionAmount() >= before) return applied;
        if (roadId >= 0 && ModDimensions.isLands(level)) SreteniePopulation.of(level).snapshot(level, this);
        Entity owner = SretenieProtection.owner(source.getEntity() == null ? source.getDirectEntity() : source.getEntity());
        if (owner instanceof ServerPlayer player && validEnemy(player) && distanceToSqr(player) <= LEASH_RADIUS * LEASH_RADIUS
                && level.getDifficulty() != net.minecraft.world.Difficulty.PEACEFUL) {
            if (aggressor == null) {
                usedOpeningScream = false;
                SretenieClip interrupted = clip();
                abandonScene();
                aggressor = player;
                provokedAt = position();
                unseen = 0;
                stopWalking();
                setTarget(player);
                setAggressive(true);
                if (interrupted == SIT_DOWN || interrupted == SEATED_IDLE || interrupted == OFFER || interrupted == STAND_UP)
                    play(STAND_UP);
                else play(WARNING);
            } else if (aggressor == player) {
                unseen = 0;
            }
        } else if (aggressor == null && visitor == null && (clip() == IDLE || clip() == WALK)) {
            stopWalking();
            play(HURT);
        }
        return applied;
    }

    private boolean validEnemy(ServerPlayer player) {
        return validVisitor(player, LEASH_RADIUS) && !player.isCreative() && !SretenieProtection.fullBox(player);
    }

    private void tickFight(ServerLevel level, SretenieClip state, int elapsed) {
        ServerPlayer target = aggressor;
        if (!validEnemy(target) || position().distanceToSqr(provokedAt) > LEASH_RADIUS * LEASH_RADIUS
                || target.position().distanceToSqr(provokedAt) > LEASH_RADIUS * LEASH_RADIUS
                || SretenieProtection.fullBox(this) || level.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            calmDown();
            return;
        }
        boolean visible = hasLineOfSight(target);
        unseen = visible ? 0 : unseen + 1;
        if (unseen >= 145) {
            calmDown();
            return;
        }
        if (state == STAND_UP || state == WARNING || state == HURT) {
            turnTo(target, 5);
            if (state == WARNING && elapsed == 5) playSound(ModSounds.SRETENIE_MOAN, .68f, .93f);
            if (elapsed >= state.duration) play(state == STAND_UP ? WARNING : IDLE);
            return;
        }
        if (state.attack()) {
            face(attackYaw);
            if (state == SCREAM && elapsed == 12) playSound(ModSounds.SRETENIE_SCREAM, .83f, 1);
            if (takeCue(state, elapsed)) strike(level, state);
            if (elapsed >= state.duration) {
                nextAttack = now() + 18;
                play(IDLE);
            }
            return;
        }
        double distance = position().distanceTo(target.position());
        if (visible && now() >= nextAttack && Math.abs(target.getY() - getY()) <= 3.0 && distance <= 9.0) {
            turnTo(target, 7);
            if (Math.abs(Mth.wrapDegrees(yawTo(target) - yBodyRot)) > 19) {
                stopWalking();
                play(IDLE);
                return;
            }
            SretenieClip attack = null;
            if (distance <= 4.45) {
                rightSweep = !rightSweep;
                attack = random.nextInt(3) == 0 ? HEAVY_SMASH : rightSweep ? SWEEP_RIGHT : SWEEP_LEFT;
            } else if (!usedOpeningScream || random.nextInt(14) == 0) {
                attack = SCREAM;
                usedOpeningScream = true;
            }
            if (attack != null) {
                stopWalking();
                attackYaw = yawTo(target);
                face(attackYaw);
                play(attack);
                return;
            }
        }
        if (now() >= nextMove) {
            nextMove = now() + 12;
            if (distance > 2.75) {
                Vec3 targetPosition = target.position();
                if (distance > 17) {
                    Vec3 direction = targetPosition.subtract(position()).normalize();
                    BlockPos forward = blockPosition().offset(Mth.floor(direction.x * 11), 0, Mth.floor(direction.z * 11));
                    var chunk = LoadedFaunaTerrain.chunk(level, forward);
                    if (chunk != null) targetPosition = Vec3.atBottomCenterOf(forward.atY(LoadedFaunaTerrain.surface(
                            chunk, net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                            forward.getX(), forward.getZ())));
                }
                navigate(level, targetPosition, 1.24);
            } else stopWalking();
        }
        if (!getNavigation().isDone()) updateStep(COMBAT_WALK);
        else {
            turnTo(target, 5);
            play(IDLE);
        }
    }

    private void calmDown() {
        if (aggressor == null) return;
        aggressor = null;
        setTarget(null);
        setAggressive(false);
        stopWalking();
        nextEncounter = now() + 240;
        if (clip() != STAND_UP) play(IDLE);
    }

    private boolean takeCue(SretenieClip state, int elapsed) {
        if (passedCue || elapsed < state.cue) return false;
        passedCue = true;
        return true;
    }

    private void strike(ServerLevel level, SretenieClip attack) {
        if (SretenieProtection.fullBox(this)) return;
        Vec3 forward = Vec3.directionFromRotation(0, attackYaw);
        double range = attack == SCREAM ? 9 : 4.7;
        double cosine = attack == SCREAM ? .65 : .38;
        float base = (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
        float damage = attack == SCREAM ? SCREAM_DAMAGE : attack == HEAVY_SMASH ? base + 5.0f : base;
        if (attack == HEAVY_SMASH) {
            Vec3 hit = position().add(forward.scale(2.4));
            level.sendParticles(ParticleTypes.POOF, hit.x, hit.y + .2, hit.z, 21, .94, .18, .94, .03);
            playSound(ModSounds.SRETENIE_SMASH, .96f, 1);
            if (roadId >= 0) SretenieTrees.strike(level, this, forward);
        }
        DamageSource source = damageSources().mobAttack(this);
        for (ServerPlayer player : level.players()) {
            if (!validEnemy(player)) continue;
            Vec3 offset = player.position().subtract(position());
            boolean hit = attack == HEAVY_SMASH ? inSmash(offset, forward) : inStrike(offset, forward, range, cosine);
            if (!hit || !hasLineOfSight(player)) continue;
            float before = player.getHealth() + player.getAbsorptionAmount();
            if (player.hurt(source, damage) && player.getHealth() + player.getAbsorptionAmount() < before) {
                player.knockback(attack == SCREAM ? 1.0 : attack == HEAVY_SMASH ? .75 : .38, -offset.x, -offset.z);
            }
        }
    }

    /** Single impact: full close circle plus a forward half-ellipse. */
    static boolean inSmash(Vec3 offset, Vec3 forward) {
        if (Math.abs(offset.y) > 2.6) return false;
        if (offset.horizontalDistanceSqr() <= SMASH_RADIUS * SMASH_RADIUS) return true;
        double along = offset.x * forward.x + offset.z * forward.z;
        if (along <= 0 || along > SMASH_FORWARD) return false;
        double across = offset.x * forward.z - offset.z * forward.x;
        double u = along / SMASH_FORWARD, v = across / SMASH_RADIUS;
        return u * u + v * v <= 1.0;
    }

    static boolean inStrike(Vec3 offset, Vec3 forward, double range, double cosine) {
        double horizontal = offset.horizontalDistance();
        return Math.abs(offset.y) <= 2.6 && horizontal <= range
                && (horizontal < 1e-4 || (offset.x * forward.x + offset.z * forward.z) >= cosine * horizontal);
    }

    boolean navigate(ServerLevel level, Vec3 target, double speed) {
        AABB body = getBoundingBox();
        Vec3 delta = target.subtract(position());
        if (delta.horizontalDistanceSqr() > 24 * 24 || !LoadedFaunaTerrain.loaded(level, body.expandTowards(delta), 3))
            return false;
        InkLandsLayout layout = InkLandsLayout.of(level);
        if (!SretenieProtection.passable(level, layout, body.move(delta))) return false;
        Path path = getNavigation().createPath(BlockPos.containing(target), 0);
        if (path == null || path.getNodeCount() < 2) return false;
        for (int i = 1; i < path.getNodeCount(); i++) {
            Vec3 point = path.getEntityPosAtNode(this, i);
            AABB at = body.move(point.subtract(position()));
            if (!LoadedFaunaTerrain.loaded(level, at, 2) || !SretenieProtection.passable(level, layout, at)) return false;
        }
        return getNavigation().moveTo(path, speed);
    }

    private void updateStep(SretenieClip walk) {
        play(walk);
        int phase = clipAge() % walk.duration;
        if (onGround() && (phase == 2 || phase == walk.duration / 2 + 2)) {
            playSound(ModSounds.SRETENIE_STEP, .63f, .93f + random.nextFloat() * .13f);
        }
    }

    private void stopWalking() {
        getNavigation().stop();
        setXxa(0);
        setZza(0);
        setSpeed(0);
    }

    private void turnTo(LivingEntity target, float degrees) {
        face(Mth.approachDegrees(yBodyRot, yawTo(target), degrees));
    }

    private float yawTo(LivingEntity target) {
        return (float) Math.toDegrees(Math.atan2(getX() - target.getX(), target.getZ() - getZ()));
    }

    private void face(float yaw) {
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    void warnProtected(ServerPlayer player) {
        if (now() < nextWarning) return;
        nextWarning = now() + 70;
        SretenieProtection.sendWarning(player);
    }

    int roadId() { return roadId; }
    long sceneReady() { return nextEncounter; }
    long attackReady() { return nextAttack; }

    void bindRoad(int slot, float health, long sceneReady, long attackReady) {
        roadId = slot;
        nextEncounter = sceneReady;
        nextAttack = attackReady;
        setHealth(health);
    }

    boolean freeToWander() {
        return visitor == null && aggressor == null && (clip() == IDLE || clip() == WALK);
    }

    void endUnobservedActions() {
        // A FULL chunk can retain the entity without ticking its AI. The roster
        // has already verified that no participant is close enough to interact.
        abandonScene();
        calmDown();
        stopWalking();
    }

    boolean startHowl() {
        if (!freeToWander() || !onGround()) return false;
        stopWalking();
        play(HOWL);
        return true;
    }

    void rehearse(ServerPlayer player) {
        rehearsalUntil = now() + 1_100;
        nextEncounter = rehearsalUntil;
        visitor = player.getUUID();
        stopWalking();
        play(NOTICE);
    }

    private void showGift(ServerLevel level) {
        Vec3 front = Vec3.directionFromRotation(0, yBodyRot);
        Vec3 right = new Vec3(front.z, 0, -front.x);
        Vec3 hand = position().add(front.scale(1.81)).add(right.scale(.62)).add(0, 1.77, 0);
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.SRETENIE_SHARDS.get(roadId))),
                hand.x, hand.y, hand.z, 9, .18, .16, .18, .025);
    }

    @Override
    protected void dropFromLootTable(DamageSource source, boolean recentlyHit) {
        if (roadId >= 0) super.dropFromLootTable(source, recentlyHit);
    }

    @Override public SoundSource getSoundSource() { return SoundSource.NEUTRAL; }

    @Override
    public void die(DamageSource source) {
        if (level() instanceof ServerLevel level && clip() != DEATH) {
            visitor = null;
            calmDown();
            stopWalking();
            play(DEATH);
            playSound(ModSounds.SRETENIE_DEATH, .92f, 1);
            if (roadId >= 0 && ModDimensions.isLands(level))
                SreteniePopulation.of(level).died(level, this);
        }
        super.die(source);
    }

    @Override
    protected void tickDeath() {
        if (++deathTime > DEATH.duration && !level().isClientSide) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }
}
