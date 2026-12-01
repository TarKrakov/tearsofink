package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.entity.patrol.PaleSoldier;
import com.tarkrakov.tearsofink.sound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;

import static com.tarkrakov.tearsofink.entity.ThirstyRules.*;

public final class ThirstyEntity extends Monster {
    public static final float WIDTH = .72f, HEIGHT = 1.16f;
    private static final float HEALTH = 14, POUNCE_DAMAGE = 6, COUNTER_MULTIPLIER = 1.45f;
    private static final double CLIMB_SPEED = .27, POUNCE_RANGE = 10;
    private static final int CLIMB_LIMIT = 80, PATH_RETRY = 12, TERRAIN_RETRY = 12;
    static final int STUCK_ASCENT_TICKS = 4;
    private static final int PHASE_HEIGHT = 32, WALL_LIP_LIMIT = 12;
    private static final int[] HOP_RANGES = {6, 4, 8};
    private static final TagKey<EntityType<?>> COUNTERS = TagKey.create(Registries.ENTITY_TYPE,
            TearsOfInk.id("thirsty_counters"));

    public enum Clip {
        IDLE(3), WALK(3.32226f), RUN(1.5f), CLIMB(2), PERCH_IDLE(4),
        JUMP_START(1.8f, 12), JUMP_AIR(2), LAND(2.5f, 13), SCREAM(2.5f, 50),
        POUNCE_START(1.8f, 17), POUNCE_AIR(.5f), POUNCE_HIT(1.23457f, 19), DEATH(3, 60);

        public final float seconds;
        public final int ticks;
        Clip(float seconds) { this(seconds, 0); }
        Clip(float seconds, int ticks) { this.seconds = seconds; this.ticks = ticks; }
    }

    private enum Action { FREE, SCREAM, CLIMB, WALL_CLIMB, PHASE_ASCENT, JUMP_START, JUMP, POUNCE_START, POUNCE, FALL, LAND }
    private static final EntityDataAccessor<Long> ANIMATION = SynchedEntityData.defineId(ThirstyEntity.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> PREVIOUS = SynchedEntityData.defineId(ThirstyEntity.class, EntityDataSerializers.LONG);
    private static final Clip[] CLIPS = Clip.values();

    private UUID packId;
    private BlockPos packOrigin, stroll, retreatSite, canopySearchSite;
    private boolean natural;
    private Action action = Action.FREE;
    private long actionUntil, pathAt, terrainAt, strollAt, voiceAt, retreatAt, hitAt;
    private long retreatDeadline, canopySearchAt, wallRetryAt;
    private Direction wallDirection;
    private int wallTopTicks, blockedAscentTicks;
    private BlockPos wallGrip;
    private Vec3 phaseOrigin, phaseExit;
    private long phaseRetryAt;
    private long answeredAt = Long.MIN_VALUE;
    private ThirstyTerrain.Climb climb;
    private BlockPos hop;
    private Arc flight;
    private int flightTick, fallTick;
    private boolean ignoreLeaves, hitSpent;
    private Vec3 step, pounceAim;
    private ThirstyRules.Round attackRound;

    public ThirstyEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, HEALTH)
                .add(Attributes.MOVEMENT_SPEED, .27).add(Attributes.ATTACK_DAMAGE, POUNCE_DAMAGE)
                .add(Attributes.FOLLOW_RANGE, DETECT).add(Attributes.STEP_HEIGHT, .9);
    }

    @Override protected PathNavigation createNavigation(Level level) {
        GroundPathNavigation paths = new GroundPathNavigation(this, level) {
            // Replanning is throttled by walk(). A block update cannot trigger an extra search.
            @Override public void recomputePath() {}
        };
        paths.setMaxVisitedNodesMultiplier(.45f);
        return paths;
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ANIMATION, 0L);
        data.define(PREVIOUS, 0L);
    }

    public Clip clip() { return CLIPS[(int) (entityData.get(ANIMATION) & 15L)]; }
    public long clipStart() { return entityData.get(ANIMATION) >>> 4; }
    public Clip previousClip() { return CLIPS[(int) (entityData.get(PREVIOUS) & 15L)]; }
    public long previousStart() { return entityData.get(PREVIOUS) >>> 4; }

    private void play(Clip clip) {
        if (clip() == clip && entityData.get(ANIMATION) != 0L) return;
        entityData.set(PREVIOUS, entityData.get(ANIMATION));
        entityData.set(ANIMATION, (level().getGameTime() << 4) | clip.ordinal());
    }

    void bind(UUID pack, BlockPos center, boolean natural) {
        this.packId = pack;
        this.packOrigin = center.immutable();
        this.natural = natural;
    }

    ThirstyPacks.Pack join(ServerLevel server) {
        if (packId == null) bind(getUUID(), blockPosition(), false);
        return ThirstyPacks.of(server).bind(packId, getUUID(), packOrigin, natural);
    }

    void leaveActiveRound(ServerLevel server) {
        if (packId == null) return;
        ThirstyPacks.Pack pack = ThirstyPacks.of(server).get(packId);
        if (pack != null && pack.round != null) pack.round.remove(getUUID());
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (packId != null) tag.putUUID("ThirstyPack", packId);
        if (packOrigin != null) tag.putLong("ThirstyOrigin", packOrigin.asLong());
        tag.putBoolean("ThirstyNatural", natural);
        if (action == Action.PHASE_ASCENT && phaseOrigin != null && phaseExit != null) {
            tag.putDouble("PhaseOriginX", phaseOrigin.x);
            tag.putDouble("PhaseOriginY", phaseOrigin.y);
            tag.putDouble("PhaseOriginZ", phaseOrigin.z);
            tag.putDouble("PhaseExitX", phaseExit.x);
            tag.putDouble("PhaseExitY", phaseExit.y);
            tag.putDouble("PhaseExitZ", phaseExit.z);
        }
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("ThirstyPack")) {
            bind(tag.getUUID("ThirstyPack"), tag.contains("ThirstyOrigin")
                    ? BlockPos.of(tag.getLong("ThirstyOrigin")) : blockPosition(), tag.getBoolean("ThirstyNatural"));
        }
        if (tag.contains("PhaseOriginX") && tag.contains("PhaseOriginY") && tag.contains("PhaseOriginZ")
                && tag.contains("PhaseExitX") && tag.contains("PhaseExitY") && tag.contains("PhaseExitZ")) {
            Vec3 origin = new Vec3(tag.getDouble("PhaseOriginX"), tag.getDouble("PhaseOriginY"), tag.getDouble("PhaseOriginZ"));
            Vec3 exit = new Vec3(tag.getDouble("PhaseExitX"), tag.getDouble("PhaseExitY"), tag.getDouble("PhaseExitZ"));
            if (Double.isFinite(origin.lengthSqr()) && Double.isFinite(exit.lengthSqr())
                    && origin.distanceToSqr(exit) <= (PHASE_HEIGHT + 3) * (PHASE_HEIGHT + 3)
                    && position().distanceToSqr(exit) <= (PHASE_HEIGHT + 3) * (PHASE_HEIGHT + 3)) {
                phaseOrigin = origin;
                phaseExit = exit;
                action = Action.PHASE_ASCENT;
            }
        }
    }

    @Override public boolean removeWhenFarAway(double distance) { return false; }
    @Override public boolean causeFallDamage(float distance, float multiplier, DamageSource source) { return false; }

    @Override public void remove(RemovalReason reason) {
        if (packId != null && level() instanceof ServerLevel server
                && (reason.shouldDestroy() || reason == RemovalReason.CHANGED_DIMENSION)) {
            ThirstyPacks.of(server).remove(packId, getUUID());
        }
        super.remove(reason);
    }

    @Override public boolean hurt(DamageSource damage, float amount) {
        if (damage.getEntity() instanceof PaleSoldier
                || damage.getEntity() != null && damage.getEntity().getType().is(COUNTERS)) amount *= COUNTER_MULTIPLIER;
        return super.hurt(damage, amount);
    }

    @Override public void die(DamageSource source) {
        if (level() instanceof ServerLevel server) {
            halt();
            ignoreLeaves = false;
            play(Clip.DEATH);
            if (packId != null) ThirstyPacks.of(server).remove(packId, getUUID());
        }
        super.die(source);
    }

    @Override protected void tickDeath() {
        if (++deathTime >= Clip.DEATH.ticks && !level().isClientSide) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(RemovalReason.KILLED);
        }
    }

    public boolean ignoresLeaves() { return ignoreLeaves; }
    boolean phasingUp() { return action == Action.PHASE_ASCENT; }
    @Override public boolean isInWall() {
        return !phasingUp() && super.isInWall();
    }
    public static boolean isLeaf(net.minecraft.world.level.block.state.BlockState state) { return ThirstyTerrain.leaves(state); }

    @Override public void tick() {
        if (isAlive() && level() instanceof ServerLevel server && !LoadedFaunaTerrain.canTick(server, this)) {
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.tick();
        if (!level().isClientSide && isAlive() && (action == Action.FREE || action == Action.LAND)) {
            // Vanilla's movement control updates body rotation after server AI.
            if (clip() == Clip.PERCH_IDLE) setYHeadRot(yBodyRot);
        }
    }

    boolean huntReady() {
        return action == Action.FREE || action == Action.CLIMB || action == Action.WALL_CLIMB || action == Action.JUMP;
    }

    boolean canSpot(LivingEntity prey) {
        int range = prey instanceof Player ? PLAYER_DETECT : DETECT;
        if (!(level() instanceof ServerLevel server) || distanceToSqr(prey) > range * range
                || !canAttack(prey) || !ThirstyTerrain.allowed(server, blockPosition())) return false;
        // Players are sensed at a distance, but solid geometry still blocks
        // every actual pounce and contact.
        return prey instanceof Player || sight(server, prey);
    }

    boolean perched(ServerLevel server) {
        return !ignoreLeaves && ThirstyTerrain.overLeaves(server, this) && hasFooting(server)
                && !ThirstyTerrain.inLeaves(server, getBoundingBox());
    }

    boolean canAmbush(ServerLevel server, LivingEntity prey) {
        return action == Action.FREE && perched(server) && canAttack(prey)
                && prey.position().subtract(position()).horizontalDistanceSqr() <= POUNCE_RANGE * POUNCE_RANGE
                && Math.abs(prey.getY() - getY()) <= 16
                && ThirstyTerrain.allowed(server, blockPosition()) && sight(server, prey);
    }

    private boolean sight(ServerLevel server, LivingEntity prey) {
        return ThirstyTerrain.sight(server, getEyePosition(), prey.getBoundingBox().getCenter(), this);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (!(level() instanceof ServerLevel server) || !isAlive()) return;
        long now = server.getGameTime();
        step = null;
        ThirstyPacks data = ThirstyPacks.of(server);
        ThirstyPacks.Pack pack = data.get(packId);
        if (pack == null || !pack.members.contains(getUUID())) pack = join(server);
        data.update(server, pack);
        LivingEntity target = ThirstyPacks.prey(server, pack);
        boolean viable = ThirstyPacks.available(server, pack, target)
                && ThirstyTerrain.allowed(server, blockPosition()) && canAttack(target);
        boolean playerHunt = viable && target instanceof Player;
        setTarget(pack.round != null && viable && !phasingUp() ? target : null);
        // Recovery is movement only. Do not interrupt it with alarms or attacks
        // until the full hitbox is clear again.
        if (phasingUp()) {
            phaseAscentStep(server, now);
            return;
        }
        if (playerHunt && pack.round == null && action == Action.SCREAM && !perched(server)) release();

        if (action == Action.FREE && ThirstyTerrain.inLeaves(server, getBoundingBox())) abortToFall(server);
        if (action == Action.POUNCE_START || action == Action.POUNCE) {
            if (attackRound == null || attackRound != pack.round || !viable || !attackRound.attacking(getUUID())) {
                hitSpent = true;
                if (action == Action.POUNCE_START) {
                    withdraw(server, target);
                    release();
                }
            }
        }

        long alarm = pack.screamAt(getUUID());
        if (now >= alarm && answeredAt != alarm) {
            answeredAt = alarm;
            float volume = alarm == pack.alarmAt ? .90f : .48f;
            playSound(ModSounds.THIRSTY_SCREAM, volume, .94f + random.nextFloat() * .12f);
            if ((!playerHunt || perched(server))
                    && (action == Action.FREE || action == Action.JUMP_START || action == Action.LAND)) {
                begin(Action.SCREAM, Clip.SCREAM, now, Clip.SCREAM.ticks);
            }
        }

        switch (action) {
            case SCREAM, LAND -> {
                freezeOnSupport(server);
                if (action == Action.SCREAM && viable) face(target.position());
                if (now >= actionUntil) release();
                return;
            }
            case CLIMB -> { climbStep(server, now); return; }
            case WALL_CLIMB -> { wallClimbStep(server, now); return; }
            case JUMP_START -> { jumpWindup(server, now); return; }
            case POUNCE_START -> { pounceWindup(server, target, now); return; }
            case JUMP, POUNCE -> { fly(server); return; }
            case FALL -> { fall(server); return; }
            default -> { }
        }

        if (attackRound != null && attackRound.withdrawing(getUUID())) {
            // The timer is a bound, not the destination. Do not finish the
            // withdrawal just because 38 ticks passed while standing on dirt.
            if ((now >= retreatAt && perched(server)) || now >= retreatDeadline) {
                attackRound.finish(getUUID());
                retreatSite = null;
            } else {
                seekCanopy(server, retreatSite, target, true);
                return;
            }
        }
        attackRound = null;

        if (pack.round != null && pack.round.waiting(getUUID()) && viable && now >= alarmEnd(pack)) {
            attack(server, pack.round, target, now);
            return;
        }
        if (playerHunt) {
            // Includes preparation, the shared alarm and the inter-round pause.
            // A hunter that already attacked may not leave its perch to chase
            // the current player until the next round opens.
            boolean waitingAfterAttack = pack.round != null && pack.round.done(getUUID());
            seekCanopy(server, target.blockPosition(), target, waitingAfterAttack);
            return;
        }

        if (now >= voiceAt) {
            voiceAt = now + 120 + random.nextInt(160);
            boolean rasp = random.nextBoolean();
            playSound(rasp ? ModSounds.THIRSTY_RASP : ModSounds.THIRSTY_WHISTLE,
                    rasp ? .38f : .32f, .90f + random.nextFloat() * .20f);
        }
        if (pack.round != null) {
            if (pack.round.done(getUUID()) || !pack.round.includes(getUUID())) {
                seekCanopy(server, retreatSite, target, true);
            } else {
                // Preserve the wildlife pack's shared alarm and launch order.
                // Before the alarm ends, wait; the attack branch handles pursuit after it.
                idle(server);
            }
            return;
        }
        if (pack.destination != null) {
            pursue(server, pack.destination, false);
            return;
        }
        if (stroll == null || now >= strollAt
                || ThirstyPacks.distanceSq(stroll, blockPosition()) < 5
                    && Math.abs(stroll.getY() - getBlockY()) < 3) {
            strollAt = now + 35 + random.nextInt(25);
            double d = ThirstyPacks.distanceSq(pack.center, blockPosition());
            BlockPos base = d > TERRITORY * TERRITORY ? pack.center : blockPosition();
            int x = base.getX() + random.nextInt(19) - 9, z = base.getZ() + random.nextInt(19) - 9;
            BlockPos point = ThirstyTerrain.surface(server, x, z, false);
            stroll = point != null && ThirstyPacks.distanceSq(point, pack.center) <= TERRITORY * TERRITORY
                    ? point : pack.center;
        }
        pursue(server, stroll, false);
    }

    private static long alarmEnd(ThirstyPacks.Pack pack) {
        return pack.callers.isEmpty() ? 0 : pack.alarmAt + (pack.callers.size() - 1) * 4L + Clip.SCREAM.ticks;
    }

    private void attack(ServerLevel server, Round round, LivingEntity target, long now) {
        double horizontal = target.position().subtract(position()).horizontalDistanceSqr();
        boolean player = target instanceof Player;
        if (round.ready(getUUID(), now) && canLaunch(player, hasFooting(server), perched(server)) && now >= terrainAt
                && horizontal <= POUNCE_RANGE * POUNCE_RANGE
                && LoadedFaunaTerrain.search(server) && sight(server, target)) {
            terrainAt = now + 6;
            Vec3 aim = aimAt(target);
            if (arc(server, aim, true) != null && round.begin(getUUID(), now)) {
                attackRound = round;
                hitSpent = false;
                hitAt = Long.MIN_VALUE;
                retreatSite = null;
                pounceAim = aim;
                face(aim);
                begin(Action.POUNCE_START, Clip.POUNCE_START, now, Clip.POUNCE_START.ticks);
                return;
            }
        }
        if (player) {
            seekCanopy(server, target.blockPosition(), target, false);
            return;
        }
        if (horizontal < 3 * 3 && onGround() && sight(server, target)) {
            // Already in range: don't abandon a valid wildlife attack while
            // waiting for its stagger slot. Player hunts use the canopy branch above.
            idle(server);
            return;
        }
        pursue(server, target.blockPosition(), true);
    }

    private Vec3 aimAt(LivingEntity target) {
        Vec3 lead = target.getDeltaMovement().multiply(4, 0, 4);
        if (lead.lengthSqr() > 2.25) lead = lead.normalize().scale(1.5);
        return target.position().add(lead);
    }

    private void pounceWindup(ServerLevel server, LivingEntity prey, long now) {
        freezeOnSupport(server);
        if (prey != null && now < actionUntil - 5) {
            pounceAim = aimAt(prey);
            face(pounceAim);
        }
        boolean supported = canLaunch(prey instanceof Player, hasFooting(server), perched(server));
        if (now < actionUntil && supported) return;
        if (!supported || prey == null || !sight(server, prey) || (flight = arc(server, pounceAim, true)) == null) {
            withdraw(server, prey);
            release();
            return;
        }
        face(pounceAim);
        startFlight(Action.POUNCE, Clip.POUNCE_AIR, true);
    }

    private void jumpWindup(ServerLevel server, long now) {
        freezeOnSupport(server);
        boolean supported = hasFooting(server);
        if (now < actionUntil && supported) return;
        if (supported && hop != null && ThirstyTerrain.supported(server, hop)
                && (flight = arc(server, Vec3.atBottomCenterOf(hop), false)) != null) {
            startFlight(Action.JUMP, Clip.JUMP_AIR, false);
        } else release();
    }

    private void startFlight(Action action, Clip clip, boolean throughLeaves) {
        this.action = action;
        flightTick = 0;
        ignoreLeaves = throughLeaves;
        play(clip);
        step = Vec3.ZERO;
        // A single entity-bound cue on a successful launch. Its source follows
        // the hunter in flight, so listeners hear the actual approach.
        if (!isSilent()) {
            boolean pounce = action == Action.POUNCE;
            level().playSound(null, this, pounce ? ModSounds.THIRSTY_POUNCE : ModSounds.THIRSTY_HOP,
                    getSoundSource(), pounce ? .90f : .48f, .94f + random.nextFloat() * .12f);
        }
    }

    private Arc arc(ServerLevel server, Vec3 aim, boolean throughLeaves) {
        Vec3 delta = aim.subtract(position());
        if (delta.horizontalDistanceSqr() > (throughLeaves ? 100 : 81) || Math.abs(delta.y) > 16) return null;
        boolean saved = ignoreLeaves;
        ignoreLeaves = throughLeaves;
        try {
            for (int duration = throughLeaves ? 9 : 11; duration <= 19; duration += 2) {
                Arc arc = new Arc(delta.x, delta.y, delta.z, duration);
                if (!arc.withinSpeed(throughLeaves ? .92 : .72, 1.48)) continue;
                boolean clear = true;
                Vec3 previous = Vec3.ZERO;
                BlockPos column = blockPosition();
                for (int t = 1; t <= duration; t++) {
                    Vec3 offset = new Vec3(delta.x * t / duration, arc.height(t), delta.z * t / duration);
                    AABB swept = getBoundingBox().move(previous).expandTowards(offset.subtract(previous));
                    BlockPos next = BlockPos.containing(position().add(offset));
                    if (!LoadedFaunaTerrain.loaded(server, swept, 2)
                            || !server.getWorldBorder().isWithinBounds(swept)
                            || !column.equals(next) && !ThirstyTerrain.allowed(server, next)
                            || !server.noBlockCollision(this, getBoundingBox().move(offset).deflate(.006))) {
                        clear = false;
                        break;
                    }
                    previous = offset;
                    column = next;
                }
                if (clear) return arc;
            }
            return null;
        } finally {
            ignoreLeaves = saved;
        }
    }

    private void fly(ServerLevel server) {
        if (flightTick == flight.ticks()) {
            abortToFall(server);
            return;
        }
        int tick = ++flightTick;
        step = new Vec3(flight.x() / flight.ticks(), flight.rise(tick), flight.z() / flight.ticks());
        if (action == Action.POUNCE && step.y <= 0 && ignoreLeaves
                && !ThirstyTerrain.inLeaves(server, getBoundingBox())
                && !ThirstyTerrain.inLeaves(server, getBoundingBox().move(step))) {
            // Restore leaf support when the rest of the arc stays outside the canopy.
            AABB remaining = getBoundingBox().expandTowards(new Vec3(
                    step.x * (flight.ticks() - tick + 1), flight.y() - flight.height(tick - 1),
                    step.z * (flight.ticks() - tick + 1)));
            if (!ThirstyTerrain.inLeaves(server, remaining)) ignoreLeaves = false;
        }
    }

    @Override public void travel(Vec3 input) {
        if (!(level() instanceof ServerLevel server) || isNoAi() || !isAlive()) {
            super.travel(input);
            return;
        }
        if (phasingUp()) {
            movePhaseStep(server);
            return;
        }
        if (step == null) {
            // Never hand an active climb back to vanilla gravity between steps.
            if (action == Action.CLIMB || action == Action.WALL_CLIMB) {
                setDeltaMovement(Vec3.ZERO);
                return;
            }
            super.travel(input);
            return;
        }

        Vec3 delta = step;
        Vec3 from = position();
        if (!ThirstyTerrain.movementAllowed(server, this, delta)) {
            halt();
            setDeltaMovement(Vec3.ZERO);
            if (action == Action.WALL_CLIMB) stopWallClimb(server);
            else if (action == Action.POUNCE || action == Action.JUMP || action == Action.CLIMB) abortToFall(server);
            return;
        }
        // Vanilla clips the step against block shapes, entities and the world border.
        setDeltaMovement(delta);
        super.move(MoverType.SELF, delta);
        Vec3 moved = position().subtract(from);
        setDeltaMovement(Vec3.ZERO);
        if (action == Action.POUNCE) contact(server, from, position());
        if ((action == Action.POUNCE || action == Action.JUMP) && moved.distanceToSqr(delta) > .004) {
            if (onGround()) landed(server);
            else abortToFall(server);
        } else if (action == Action.WALL_CLIMB || action == Action.CLIMB) {
            // Horizontal collision while rising is normal. Once at the lip,
            // however, a blocked horizontal transfer must recover too, not fall.
            boolean blocked = delta.y > .05
                    ? moved.y < delta.y * .25
                    : delta.lengthSqr() > .0001 && moved.dot(delta) < delta.lengthSqr() * .25;
            if (blocked) {
                if (++blockedAscentTicks >= STUCK_ASCENT_TICKS) recoverClimb(server);
            } else if (delta.lengthSqr() > .0001) {
                blockedAscentTicks = 0;
            }
        } else if (action == Action.FALL && onGround()) {
            landed(server);
        }
    }

    @Override public void move(MoverType type, Vec3 delta) {
        // Only the validated recovery step may move a phasing hunter.
        if (level() instanceof ServerLevel && isAlive() && phasingUp()) return;
        if (level() instanceof ServerLevel server && isAlive() && !ThirstyTerrain.movementAllowed(server, this, delta)) {
            halt();
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        super.move(type, delta);
    }

    private void contact(ServerLevel server, Vec3 from, Vec3 to) {
        LivingEntity prey = getTarget();
        if (hitSpent || prey == null || !prey.isAlive() || !canAttack(prey)
                || !ThirstyTerrain.allowed(server, prey.blockPosition())) return;
        Vec3 middle = new Vec3(0, HEIGHT / 2, 0);
        AABB reach = prey.getBoundingBox().inflate(WIDTH / 2 + .08, HEIGHT / 2 + .06, WIDTH / 2 + .08);
        var contact = reach.contains(from.add(middle)) ? java.util.Optional.of(from.add(middle))
                : reach.clip(from.add(middle), to.add(middle));
        if (contact.isEmpty() || !ThirstyTerrain.sight(server, contact.get(),
                prey.getBoundingBox().getCenter(), this)) return;
        hitSpent = true;
        hitAt = server.getGameTime();
        play(Clip.POUNCE_HIT);
        doHurtTarget(prey);
    }

    private void abortToFall(ServerLevel server) {
        action = Action.FALL;
        climb = null;
        hop = null;
        ignoreLeaves = ThirstyTerrain.inLeaves(server, getBoundingBox());
        fallTick = 0;
        step = Vec3.ZERO;
        if (clip() != Clip.POUNCE_HIT) play(Clip.JUMP_AIR);
    }

    private void fall(ServerLevel server) {
        boolean inLeaves = ThirstyTerrain.inLeaves(server, getBoundingBox());
        ignoreLeaves = inLeaves;
        if (!inLeaves) {
            step = new Vec3(0, -Math.min(.92, .22 + .06 * fallTick++), 0);
            return;
        }
        // Prefer descending through the bush. If a solid block is below, try a loaded outlet.
        Vec3 down = new Vec3(0, -.26, 0);
        if (recoveryStep(server, down)) { step = down; return; }
        if (fallTick++ % 8 == 0 || hop == null) {
            hop = null;
            outer:
            for (int depth = 1; depth <= 4; depth++) for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos end = blockPosition().relative(dir, depth);
                Vec3 delta = Vec3.atBottomCenterOf(end).subtract(position());
                delta = new Vec3(delta.x, 0, delta.z);
                AABB endBody = getBoundingBox().move(delta);
                if (!ThirstyTerrain.inLeaves(server, endBody) && recoveryStep(server, delta)) {
                    hop = end;
                    break outer;
                }
            }
        }
        if (hop != null) {
            Vec3 toward = Vec3.atBottomCenterOf(hop).subtract(position()).multiply(1, 0, 1);
            step = toward.length() > .24 ? toward.normalize().scale(.24) : toward;
        } else {
            Vec3 up = new Vec3(0, .22, 0);
            step = recoveryStep(server, up) ? up : Vec3.ZERO;
        }
    }

    private boolean recoveryStep(ServerLevel server, Vec3 delta) {
        AABB swept = getBoundingBox().expandTowards(delta);
        return ThirstyTerrain.movementAllowed(server, this, delta) && server.noBlockCollision(this, swept.deflate(.003));
    }

    private void landed(ServerLevel server) {
        ignoreLeaves = ThirstyTerrain.inLeaves(server, getBoundingBox());
        if (ignoreLeaves) {
            if (action != Action.FALL) abortToFall(server);
            return;
        }
        long now = server.getGameTime();
        boolean hit = clip() == Clip.POUNCE_HIT && now < hitAt + Clip.POUNCE_HIT.ticks;
        int recovery = hit ? (int) (hitAt + Clip.POUNCE_HIT.ticks - now) : Clip.LAND.ticks;
        withdraw(server, getTarget());
        retreatAt += recovery;
        retreatDeadline += recovery;
        begin(Action.LAND, hit ? Clip.POUNCE_HIT : Clip.LAND, now, recovery);
    }

    private void withdraw(ServerLevel server, LivingEntity prey) {
        if (attackRound == null || !attackRound.attacking(getUUID())) return;
        attackRound.retreat(getUUID());
        retreatAt = server.getGameTime() + RETREAT;
        retreatDeadline = server.getGameTime() + RETREAT_LIMIT;
        canopySearchAt = 0;
        canopySearchSite = null;
        if (prey == null) prey = getTarget();
        Vec3 away = prey == null ? getLookAngle().scale(-1) : position().subtract(prey.position());
        double heading = Math.atan2(away.z, away.x);
        for (int i = 0; i < 9; i++) {
            double angle = heading + ((i & 1) == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 7;
            int x = getBlockX() + Mth.floor(Math.cos(angle) * 9);
            int z = getBlockZ() + Mth.floor(Math.sin(angle) * 9);
            BlockPos candidate = ThirstyTerrain.surface(server, x, z, false);
            if (candidate != null) {
                retreatSite = candidate;
                break;
            }
        }
    }

    private boolean approachClimb(ServerLevel server, boolean running, long now) {
        if (climb == null) return false;
        if (now >= terrainAt + 70 || !ThirstyTerrain.supported(server, climb.crown())) {
            climb = null;
            return false;
        }
        if (position().distanceToSqr(Vec3.atBottomCenterOf(climb.foot())) < .42) {
            face(Vec3.atCenterOf(climb.foot().relative(climb.towardTrunk())));
            begin(Action.CLIMB, Clip.CLIMB, now, CLIMB_LIMIT);
            ignoreLeaves = true;
        } else walk(server, climb.foot(), running);
        return true;
    }

    /** Find a tree even if the desired target is already within melee distance.
     * On a crown, deliberately wait for the player or the next wave. */
    private void seekCanopy(ServerLevel server, BlockPos goal, LivingEntity prey, boolean withdrawing) {
        long now = server.getGameTime();
        if (perched(server)) {
            canopySearchSite = null;
            if (withdrawing || prey == null || canAmbush(server, prey)) {
                idle(server);
                if (prey != null) face(prey.position());
                return;
            }
            if (prey instanceof Player
                    && prey.position().subtract(position()).horizontalDistanceSqr() <= POUNCE_RANGE * POUNCE_RANGE) {
                // Don't climb down into the player's reach merely because a
                // branch or trunk blocks this particular launch angle.
                if (now >= terrainAt && LoadedFaunaTerrain.search(server)) {
                    terrainAt = now + TERRAIN_RETRY;
                    if (findAmbushHop(server, prey, now)) return;
                }
                idle(server);
                face(prey.position());
                return;
            }
            if (goal != null) pursue(server, goal, false);
            return;
        }
        if (approachClimb(server, true, now)) return;
        if (now >= terrainAt && hasFooting(server) && LoadedFaunaTerrain.search(server)) {
            terrainAt = now + TERRAIN_RETRY;
            climb = nearestClimb(server);
            if (approachClimb(server, true, now)) return;
        }
        // No accessible tree in the local search: keep relocating instead of
        // idling beside the victim or waiting out the round on the ground.
        if (canopySearchSite == null || now >= canopySearchAt
                || ThirstyPacks.distanceSq(canopySearchSite, blockPosition()) < 4) {
            canopySearchSite = null;
            canopySearchAt = now + 24;
            Vec3 heading = goal == null ? getLookAngle() : Vec3.atBottomCenterOf(goal).subtract(position());
            if (prey != null && (withdrawing || heading.horizontalDistanceSqr() < 12 * 12))
                heading = position().subtract(prey.position());
            double angle = Math.atan2(heading.z, heading.x);
            for (int i = 0; i < 8; i++) {
                double a = angle + ((i & 1) == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 4;
                int x = Mth.floor(getX() + Math.cos(a) * 7), z = Mth.floor(getZ() + Math.sin(a) * 7);
                BlockPos candidate = ThirstyTerrain.surface(server, x, z, false);
                if (candidate != null) {
                    canopySearchSite = candidate;
                    break;
                }
            }
        }
        if (canopySearchSite != null) walk(server, canopySearchSite, true);
        else if (goal != null && ThirstyPacks.distanceSq(goal, blockPosition()) >= 4) walk(server, goal, true);
        else idle(server);
    }

    private boolean findAmbushHop(ServerLevel server, LivingEntity prey, long now) {
        double heading = Math.atan2(prey.getZ() - getZ(), prey.getX() - getX());
        for (int distance : new int[]{3, 5, 7}) {
            for (int i = 0; i < 8; i++) {
                double angle = heading + i * Math.TAU / 8;
                int x = Mth.floor(getX() + Math.cos(angle) * distance);
                int z = Mth.floor(getZ() + Math.sin(angle) * distance);
                BlockPos next = ThirstyTerrain.surface(server, x, z, true);
                if (next == null || Math.abs(next.getY() - getY()) > 4) continue;
                Vec3 feet = Vec3.atBottomCenterOf(next);
                if (feet.subtract(prey.position()).horizontalDistanceSqr() > POUNCE_RANGE * POUNCE_RANGE
                        || !ThirstyTerrain.sight(server, feet.add(0, getEyeHeight(), 0),
                                prey.getBoundingBox().getCenter(), this)
                        || arc(server, feet, false) == null) continue;
                hop = next;
                face(feet);
                begin(Action.JUMP_START, Clip.JUMP_START, now, Clip.JUMP_START.ticks);
                return true;
            }
        }
        return false;
    }

    private ThirstyTerrain.Climb nearestClimb(ServerLevel server) {
        // Bounded concentric probes: close trees first, then a few wider probes.
        for (int radius : new int[]{0, 1, 2, 3, 5, 8}) {
            int samples = radius == 0 ? 1 : radius <= 2 ? 8 : 12;
            double offset = radius <= 2 ? 0 : random.nextDouble() * Math.TAU;
            ThirstyTerrain.Climb best = null;
            double distance = Double.MAX_VALUE;
            for (int i = 0; i < samples; i++) {
                double a = offset + i * Math.TAU / samples;
                int x = Mth.floor(getX() + Math.cos(a) * radius), z = Mth.floor(getZ() + Math.sin(a) * radius);
                var candidate = ThirstyTerrain.climbAt(server, x, z);
                if (candidate == null || Math.abs(candidate.foot().getY() - getY()) >= 3) continue;
                double d = position().distanceToSqr(Vec3.atBottomCenterOf(candidate.foot()));
                if (d < distance) { distance = d; best = candidate; }
            }
            if (best != null) return best;
        }
        return null;
    }

    private void pursue(ServerLevel server, BlockPos goal, boolean running) {
        long now = server.getGameTime();
        if (approachClimb(server, running, now)) return;
        if (goal == null || ThirstyPacks.distanceSq(goal, blockPosition()) < 5
                && Math.abs(goal.getY() - getBlockY()) < 3) {
            idle(server);
            return;
        }
        boolean crown = ThirstyTerrain.overLeaves(server, this);
        if (now >= terrainAt && hasFooting(server) && LoadedFaunaTerrain.search(server)) {
            terrainAt = now + TERRAIN_RETRY;
            if (crown && findHop(server, goal, running, now)) return;
            if (!crown) {
                climb = findClimb(server, goal);
                if (climb != null) {
                    walk(server, climb.foot(), running);
                    return;
                }
            }
        }
        walk(server, goal, running);
    }

    private boolean findHop(ServerLevel server, BlockPos goal, boolean running, long now) {
        double heading = Math.atan2(goal.getZ() + .5 - getZ(), goal.getX() + .5 - getX());
        for (int distance : HOP_RANGES) {
            for (int i = 0; i < 5; i++) {
                double angle = heading + ((i & 1) == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 8;
                int x = Mth.floor(getX() + Math.cos(angle) * distance), z = Mth.floor(getZ() + Math.sin(angle) * distance);
                BlockPos next = ThirstyTerrain.surface(server, x, z, true);
                if (next != null && Math.abs(next.getY() - getY()) <= 4
                        && ThirstyPacks.distanceSq(next, goal) + 4 < ThirstyPacks.distanceSq(blockPosition(), goal)
                        && arc(server, Vec3.atBottomCenterOf(next), false) != null) {
                    hop = next;
                    face(Vec3.atBottomCenterOf(next));
                    begin(Action.JUMP_START, Clip.JUMP_START, now, Clip.JUMP_START.ticks);
                    return true;
                }
            }
        }
        if (Math.abs(goal.getY() - getY()) > 3 || running) {
            for (int i = 0; i < 5; i++) {
                double angle = heading + ((i & 1) == 0 ? 1 : -1) * ((i + 1) / 2) * Math.PI / 6;
                int x = Mth.floor(getX() + Math.cos(angle) * 6), z = Mth.floor(getZ() + Math.sin(angle) * 6);
                BlockPos ground = ThirstyTerrain.surface(server, x, z, false);
                if (ground != null && arc(server, Vec3.atBottomCenterOf(ground), false) != null) {
                    hop = ground;
                    face(Vec3.atBottomCenterOf(ground));
                    begin(Action.JUMP_START, Clip.JUMP_START, now, Clip.JUMP_START.ticks);
                    return true;
                }
            }
        }
        return false;
    }

    private ThirstyTerrain.Climb findClimb(ServerLevel server, BlockPos goal) {
        double heading = Math.atan2(goal.getZ() + .5 - getZ(), goal.getX() + .5 - getX());
        for (int i = 0; i < 13; i++) {
            double angle = heading + i * Math.PI / 4;
            int r = i == 0 ? 0 : i < 9 ? 2 : 5;
            int x = Mth.floor(getX() + Math.cos(angle) * r), z = Mth.floor(getZ() + Math.sin(angle) * r);
            var site = ThirstyTerrain.climbAt(server, x, z);
            if (site != null && Math.abs(site.foot().getY() - getY()) < 3) return site;
        }
        return null;
    }

    private void climbStep(ServerLevel server, long now) {
        Vec3 goal = Vec3.atBottomCenterOf(climb.crown());
        if (now >= actionUntil || !ThirstyTerrain.supported(server, climb.crown())) {
            recoverClimb(server);
            return;
        }
        // Use the planned shaft, not the current rounded column: at a trunk
        // corner the latter can change while the body is still on the same tree.
        face(Vec3.atCenterOf(climb.foot().relative(climb.towardTrunk())));
        Vec3 remaining = goal.subtract(position());
        if (Math.abs(remaining.y) <= .002 && remaining.horizontalDistanceSqr() <= .0001
                && ThirstyTerrain.space(server, getBoundingBox())
                && !ThirstyTerrain.inLeaves(server, getBoundingBox())) {
            release();
            step = new Vec3(0, -.025, 0);
            play(Clip.PERCH_IDLE);
            return;
        }
        // Hold height while pulling across the edge; never drop off the trunk
        // just because X/Z have not yet reached the centre of the landing.
        double rise = remaining.y < 0 && remaining.horizontalDistanceSqr() > .0001
                ? 0 : Mth.clamp(remaining.y, -.12, CLIMB_SPEED);
        step = new Vec3(Mth.clamp(remaining.x, -.12, .12), rise,
                Mth.clamp(remaining.z, -.12, .12));
        if (step.lengthSqr() < .000001 && ++blockedAscentTicks >= STUCK_ASCENT_TICKS)
            recoverClimb(server);
    }

    /** Climb any solid wall when movement is blocked, using actual collision
     * shapes, not a log whitelist. Leaves are NOT ignored in this mode. */
    private BlockPos wallGrip(ServerLevel server, Direction direction) {
        // Check the face and both adjacent corners, including diagonal contact.
        for (int side : new int[]{0, -1, 1}) {
            double dx = direction.getStepX() * .36 + direction.getStepZ() * side * .28;
            double dz = direction.getStepZ() * .36 - direction.getStepX() * side * .28;
            AABB probe = getBoundingBox().move(dx, 0, dz).deflate(.005);
            if (LoadedFaunaTerrain.loaded(server, probe, 1) && !server.noBlockCollision(this, probe)) {
                return BlockPos.containing(getX() + direction.getStepX() * .74 + direction.getStepZ() * side * .74,
                        getY(), getZ() + direction.getStepZ() * .74 - direction.getStepX() * side * .74);
            }
        }
        return null;
    }

    private boolean tryWallClimb(ServerLevel server, BlockPos desired, long now) {
        if (now < wallRetryAt || ignoreLeaves || !(horizontalCollision || getNavigation().isDone()
                || desired.getY() > getY() + 1)) return false;
        Vec3 heading = Vec3.atBottomCenterOf(desired).subtract(position());
        Direction best = null;
        BlockPos grip = null;
        double score = desired.getY() > getY() + 1 ? -.01 : .01;
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            double dot = heading.x * direction.getStepX() + heading.z * direction.getStepZ();
            if (dot <= score) continue;
            BlockPos contact = wallGrip(server, direction);
            if (contact != null) {
                best = direction;
                grip = contact;
                score = dot;
            }
        }
        if (best == null) return false;
        wallDirection = best;
        wallGrip = grip;
        wallTopTicks = 0;
        ignoreLeaves = false;
        face(position().add(best.getStepX(), 0, best.getStepZ()));
        begin(Action.WALL_CLIMB, Clip.CLIMB, now, CLIMB_LIMIT);
        return true;
    }

    private void wallClimbStep(ServerLevel server, long now) {
        if (wallDirection == null || wallGrip == null || now >= actionUntil) {
            recoverClimb(server);
            return;
        }
        BlockPos contact = wallGrip(server, wallDirection);
        if (contact == null && wallTopTicks == 0
                && !ThirstyTerrain.supported(server, BlockPos.containing(wallGrip.getX() + .5, getY(), wallGrip.getZ() + .5))) {
            // At a bend, prefer another nearby face to releasing the grip.
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos next = wallGrip(server, direction);
                if (next != null) {
                    contact = next;
                    wallDirection = direction;
                    break;
                }
            }
        }
        if (contact != null) {
            wallGrip = contact;
            wallTopTicks = 0;
            Vec3 toward = Vec3.atBottomCenterOf(wallGrip).subtract(position());
            face(Vec3.atBottomCenterOf(wallGrip));
            actionUntil = now + CLIMB_LIMIT;
            step = new Vec3(Mth.clamp(toward.x, -.12, .12), CLIMB_SPEED,
                    Mth.clamp(toward.z, -.12, .12));
            return;
        }
        // No face at body height: transfer to the last gripped column and
        // verify support before releasing. Keep height during the transfer.
        Vec3 top = Vec3.atBottomCenterOf(wallGrip);
        Vec3 toward = top.subtract(position());
        face(top);
        if (toward.horizontalDistanceSqr() <= .0004) {
            if (hasFooting(server)) {
                stopWallClimb(server);
                step = new Vec3(0, -.025, 0);
                return;
            }
            BlockPos feet = BlockPos.containing(top.x, getY(), top.z);
            if (ThirstyTerrain.supported(server, feet) && getY() - feet.getY() <= CLIMB_SPEED) {
                step = new Vec3(0, -.12, 0);
                return;
            }
            recoverClimb(server);
            return;
        }
        if (++wallTopTicks >= WALL_LIP_LIMIT) {
            recoverClimb(server);
            return;
        }
        step = new Vec3(Mth.clamp(toward.x, -.24, .24), 0, Mth.clamp(toward.z, -.24, .24));
    }

    private void recoverClimb(ServerLevel server) {
        Direction toward = action == Action.CLIMB && climb != null ? climb.towardTrunk() : wallDirection;
        if (beginPhaseAscent(server, toward)) return;
        // No safe exit exists. Abandon this route briefly instead of immediately
        // repeating the same upward/downward loop or phasing into a closed block.
        long now = server.getGameTime();
        if (hasFooting(server) && !ThirstyTerrain.inLeaves(server, getBoundingBox())) release();
        else abortToFall(server);
        wallDirection = null;
        wallGrip = null;
        wallRetryAt = now + 24;
        terrainAt = now + 24;
        pathAt = 0;
        canopySearchSite = null;
    }

    /** Bounded emergency escape: find a real open, supported destination
     * above this column or the neighbouring faces, before phasing any block. */
    private Vec3 findPhaseExit(ServerLevel server, Direction toward) {
        BlockPos start = blockPosition();
        int limit = Math.min(server.getMaxBuildHeight() - 2, start.getY() + PHASE_HEIGHT);
        // A planned canopy is preferable to a random nearby branch.
        if (climb != null) {
            Vec3 crown = Vec3.atBottomCenterOf(climb.crown());
            if (crown.y >= getY() - CLIMB_SPEED && crown.y <= limit
                    && crown.subtract(position()).horizontalDistanceSqr() <= 4
                    && phaseDestinationSafe(server, crown, true)
                    && ThirstyTerrain.movementAllowed(server, this, crown.subtract(position()))) return crown;
        }
        int dx = toward == null ? 0 : toward.getStepX();
        int dz = toward == null ? 0 : toward.getStepZ();
        // Search all eight neighbours too: a diagonal trunk or an offset
        // branch can have the only usable landing at this height.
        int[][] offsets = {{dx, dz}, {0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1},
                {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};
        boolean grounded = hasFooting(server);
        for (int y = start.getY(); y <= limit; y++) {
            if (y < getY() - CLIMB_SPEED || y == start.getY() && grounded) continue;
            for (int[] offset : offsets) {
                BlockPos candidate = new BlockPos(start.getX() + offset[0], y, start.getZ() + offset[1]);
                Vec3 feet = Vec3.atBottomCenterOf(candidate);
                if (feet.distanceToSqr(position()) < .0001 || !ThirstyTerrain.supported(server, candidate)) continue;
                if (ThirstyTerrain.allowed(server, candidate)
                        && ThirstyTerrain.movementAllowed(server, this, feet.subtract(position()))) return feet;
            }
        }
        return null;
    }

    private boolean phaseDestinationSafe(ServerLevel server, Vec3 feet, boolean support) {
        BlockPos at = BlockPos.containing(feet);
        if (!ThirstyTerrain.allowed(server, at)
                || !ThirstyTerrain.space(server, ThirstyTerrain.body(feet))) return false;
        return !support || ThirstyTerrain.supported(server, at);
    }

    private boolean beginPhaseAscent(ServerLevel server, Direction toward) {
        Vec3 exit = findPhaseExit(server, toward);
        if (exit == null) return false;
        phaseOrigin = position();
        phaseExit = exit;
        phaseRetryAt = 0;
        climb = null;
        hop = null;
        wallDirection = null;
        wallGrip = null;
        ignoreLeaves = false;
        begin(Action.PHASE_ASCENT, Clip.CLIMB, server.getGameTime(), 0);
        step = Vec3.ZERO;
        return true;
    }

    private void phaseAscentStep(ServerLevel server, long now) {
        halt();
        setDeltaMovement(Vec3.ZERO);
        ignoreLeaves = false;
        play(Clip.CLIMB);
        step = Vec3.ZERO;
        if (phaseExit == null || phaseOrigin == null) {
            release();
            return;
        }
        // Wait for unloaded chunks rather than requesting them or losing the
        // saved escape. If construction changes the destination, seek an exit
        // again or reverse to the original free position.
        if (!LoadedFaunaTerrain.loaded(server, ThirstyTerrain.body(phaseExit), 2)) return;
        boolean returning = phaseExit.equals(phaseOrigin);
        if (!phaseDestinationSafe(server, phaseExit, !returning)) {
            if (now < phaseRetryAt) return;
            phaseRetryAt = now + 12;
            Vec3 exit = findPhaseExit(server, null);
            if (exit != null && exit.distanceToSqr(phaseOrigin) <= (PHASE_HEIGHT + 3) * (PHASE_HEIGHT + 3)) {
                phaseExit = exit;
            } else if (phaseDestinationSafe(server, phaseOrigin, false)) {
                phaseExit = phaseOrigin;
            }
            return;
        }
        Vec3 delta = phaseExit.subtract(position());
        if (delta.lengthSqr() <= .000001) {
            // No noclip flag remains on the entity, and the full body has
            // been checked with ordinary block collision before resuming AI.
            finishPhaseAscent(server);
            return;
        }
        step = new Vec3(Mth.clamp(delta.x, -.12, .12), Mth.clamp(delta.y, -CLIMB_SPEED, CLIMB_SPEED),
                Mth.clamp(delta.z, -.12, .12));
    }

    private void movePhaseStep(ServerLevel server) {
        if (step == null || step.lengthSqr() < .0000001) return;
        if (!ThirstyTerrain.movementAllowed(server, this, step)) return;
        // Scope vanilla's noPhysics to this one physical move, not the whole
        // entity or combat. Normal block queries still see solid geometry.
        noPhysics = true;
        try {
            super.move(MoverType.SELF, step);
        } finally {
            noPhysics = false;
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private void finishPhaseAscent(ServerLevel server) {
        phaseExit = null;
        phaseOrigin = null;
        noPhysics = false;
        wallRetryAt = server.getGameTime() + 12;
        pathAt = 0;
        terrainAt = 0;
        release();
        step = new Vec3(0, -.025, 0);
        play(ThirstyTerrain.overLeaves(server, this) ? Clip.PERCH_IDLE : Clip.IDLE);
    }

    private void stopWallClimb(ServerLevel server) {
        wallDirection = null;
        wallGrip = null;
        wallRetryAt = server.getGameTime() + 12;
        pathAt = 0;
        release();
    }

    private void walk(ServerLevel server, BlockPos desired, boolean running) {
        long now = server.getGameTime();
        if (tryWallClimb(server, desired, now)) return;
        if (now >= pathAt && LoadedFaunaTerrain.search(server)) {
            pathAt = now + PATH_RETRY;
            Vec3 offset = Vec3.atBottomCenterOf(desired).subtract(position());
            BlockPos goal = desired;
            if (offset.horizontalDistanceSqr() > 15 * 15 || Math.abs(offset.y) > 4) {
                Vec3 flat = offset.multiply(1, 0, 1);
                if (flat.lengthSqr() > 15 * 15) flat = flat.normalize().scale(15);
                BlockPos stage = BlockPos.containing(position().add(flat));
                goal = ThirstyTerrain.surface(server, stage.getX(), stage.getZ(), false);
            }
            if (goal != null && LoadedFaunaTerrain.loaded(server, getBoundingBox().inflate(34, 0, 34), 0)
                    && ThirstyTerrain.allowed(server, goal)) {
                var path = getNavigation().createPath(goal, 0);
                if (path != null) {
                    boolean valid = true;
                    for (int i = 0; i < path.getNodeCount(); i++) {
                        var node = path.getNode(i);
                        if (!ThirstyTerrain.allowed(server, new BlockPos(node.x, node.y, node.z))) {
                            valid = false;
                            break;
                        }
                    }
                    if (valid) getNavigation().moveTo(path, running ? 1.42 : 1.05);
                }
            }
        }
        if (getNavigation().isDone()) {
            // A short physical approach can reach a wall or trunk that the
            // ground navigator considers inaccessible. Never force chunks.
            Vec3 toward = Vec3.atBottomCenterOf(desired).subtract(position()).multiply(1, 0, 1);
            if (toward.lengthSqr() > .04 && hasFooting(server)) {
                halt();
                face(Vec3.atBottomCenterOf(desired));
                double speed = running ? .30 : .20;
                Vec3 flat = toward.length() > speed ? toward.normalize().scale(speed) : toward;
                step = flat.add(0, -.025, 0);
                play(running ? Clip.RUN : Clip.WALK);
            } else idle(server);
        } else play(running ? Clip.RUN : Clip.WALK);
    }

    private void idle(ServerLevel server) {
        halt();
        play(ThirstyTerrain.overLeaves(server, this) ? Clip.PERCH_IDLE : Clip.IDLE);
    }

    private void face(Vec3 point) {
        Vec3 direction = point.subtract(position());
        if (direction.horizontalDistanceSqr() < .0001) return;
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        setYRot(yaw);
        yBodyRot = yaw;
        setYHeadRot(yaw);
    }

    private void begin(Action action, Clip clip, long now, int duration) {
        halt();
        setDeltaMovement(Vec3.ZERO);
        this.action = action;
        blockedAscentTicks = 0;
        this.actionUntil = now + duration;
        if (onGround()) step = new Vec3(0, -.015, 0);
        play(clip);
    }

    private boolean hasFooting(ServerLevel server) {
        return onGround() || server.getBlockCollisions(this, getBoundingBox().move(0, -.025, 0)).iterator().hasNext();
    }

    private void freezeOnSupport(ServerLevel server) {
        halt();
        if (hasFooting(server)) step = new Vec3(0, -.015, 0);
    }

    private void halt() {
        getNavigation().stop();
        setSpeed(0);
        setXxa(0);
        setZza(0);
    }

    private void release() {
        action = Action.FREE;
        blockedAscentTicks = 0;
        ignoreLeaves = false;
        step = null;
        climb = null;
        hop = null;
    }
}
