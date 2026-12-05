package com.tarkrakov.tearsofink.skill;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.particle.ModParticles;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class BookSkillActions {
    private static final double REACH = 6;
    private static final double REPULSE_RADIUS = 4;
    private static final double GRACE_CONE = Math.cos(Math.toRadians(45));
    private static final float GRACE_HEAL = 6;
    private static final int IMPULSE_LOCK = 60;
    private static final TagKey<EntityType<?>> IMMUNE = TagKey.create(Registries.ENTITY_TYPE,
            TearsOfInk.id("book_impulse_immune"));
    private static final AttachmentType<Long> IMPULSE_UNTIL =
            AttachmentRegistry.create(TearsOfInk.id("book_impulse_until"));

    private BookSkillActions() {}

    // Query and apply use identical eligibility checks. Only the server may apply an action.
    static boolean run(BookSkill.Action action, ServerPlayer player, boolean apply) {
        return switch (action) {
            case GRASP -> grasp(player, apply);
            case REPULSE -> repulse(player, apply);
            case GRACE -> grace(player, apply);
            case CLEANSE -> cleanse(player, apply);
            case PASSIVE -> false;
        };
    }

    private static boolean grasp(ServerPlayer player, boolean apply) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(REACH));
        LivingEntity selected = null;
        double nearest = REACH * REACH + 1;
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                new AABB(eye, end).inflate(0.5), e -> e != player && e.isPickable() && e.isAlive())) {
            AABB box = target.getBoundingBox().inflate(target.getPickRadius());
            Vec3 hit = box.contains(eye) ? eye : box.clip(eye, end).orElse(null);
            if (hit != null && eye.distanceToSqr(hit) < nearest) {
                nearest = eye.distanceToSqr(hit);
                selected = target;
            }
        }
        if (!(selected instanceof Mob target) || !canMove(player, target, REACH)) return false;
        Vec3 contact = eye.add(player.getLookAngle().scale(Math.sqrt(nearest)));
        if (player.level().clip(new ClipContext(eye, contact, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
                .getType() != HitResult.Type.MISS) return false;
        Vec3 toward = player.getBoundingBox().getCenter().subtract(target.getBoundingBox().getCenter());
        if (toward.lengthSqr() < 0.75 * 0.75) return false;
        if (apply) {
            impulse(target, toward.normalize(), Math.min(1.2, toward.length() * .24));
            Vec3 from = player.getEyePosition();
            Vec3 to = target.getBoundingBox().getCenter();
            for (int i = 1; i <= 8; i++) {
                Vec3 at = from.lerp(to, i / 8d);
                player.serverLevel().sendParticles(ModParticles.INK_SPARK, at.x, at.y, at.z, 2, .08, .08, .08, .01);
            }
            sound(player, SoundEvents.SQUID_SQUIRT, 1.35f);
        }
        return true;
    }

    private static boolean repulse(ServerPlayer player, boolean apply) {
        var targets = player.serverLevel().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(REPULSE_RADIUS),
                target -> canMove(player, target, REPULSE_RADIUS));
        if (targets.isEmpty()) return false;
        if (apply) {
            for (Mob target : targets) {
                Vec3 away = target.position().subtract(player.position()).multiply(1, 0, 1).normalize();
                if (away.lengthSqr() == 0) {
                    double angle = player.getYRot() * Math.PI / 180;
                    away = new Vec3(-Math.sin(angle), 0, Math.cos(angle));
                }
                impulse(target, away, .9);
            }
            for (int i = 0; i < 24; i++) {
                double angle = i * Math.PI / 12;
                player.serverLevel().sendParticles(ModParticles.TEAR_GLINT, player.getX(), player.getY() + .6,
                        player.getZ(), 0, Math.cos(angle) * .22, .02, Math.sin(angle) * .22, 1);
            }
            sound(player, SoundEvents.BREEZE_JUMP, 1.55f);
        }
        return true;
    }

    static boolean hostile(ServerPlayer player, LivingEntity target) {
        return target instanceof Mob mob && !player.isAlliedTo(mob) && !mob.isAlliedTo(player)
                && !(mob instanceof OwnableEntity own && own.getOwnerUUID() != null)
                && (mob instanceof Enemy || mob.getTarget() == player);
    }

    private static boolean canMove(ServerPlayer player, Mob target, double range) {
        Long until = target.getAttached(IMPULSE_UNTIL);
        return target.isAlive() && target.isPushable() && !target.isNoAi() && !target.isPassenger() && !target.isVehicle()
                && !(target instanceof TrialBoss) && !target.getType().is(IMMUNE)
                && target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE) < .5
                && (until == null || until <= player.serverLevel().getGameTime())
                && target.distanceToSqr(player) <= range * range && hostile(player, target)
                && player.hasLineOfSight(target) && PantheonCombat.permitsInteraction(target, player);
    }

    private static void impulse(Mob target, Vec3 direction, double force) {
        double strength = force * (1 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
        target.setDeltaMovement(direction.scale(strength).add(0,
                target.onGround() ? .17 : target.getDeltaMovement().y, 0));
        target.hasImpulse = true;
        target.setAttached(IMPULSE_UNTIL, target.level().getGameTime() + IMPULSE_LOCK);
    }

    private static boolean grace(ServerPlayer player, boolean apply) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        LivingEntity selected = null;
        double bestAlignment = GRACE_CONE;
        double nearest = Double.POSITIVE_INFINITY;
        for (LivingEntity target : player.serverLevel().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(REACH), e -> e != player && e.isAlive() && !e.isSpectator()
                        && e.getHealth() < e.getMaxHealth() && e.distanceToSqr(player) <= REACH * REACH
                        && ally(player, e) && player.hasLineOfSight(e))) {
            double alignment = look.dot(target.getEyePosition().subtract(eye).normalize());
            double distance = player.distanceToSqr(target);
            if (alignment > bestAlignment || alignment == bestAlignment && distance < nearest) {
                selected = target;
                bestAlignment = alignment;
                nearest = distance;
            }
        }
        if (player.getHealth() >= player.getMaxHealth() && selected == null) return false;
        if (apply) {
            player.heal(GRACE_HEAL);
            sparkle(player, ModParticles.TEAR_GLINT);
            if (selected != null) {
                selected.heal(GRACE_HEAL);
                sparkle(selected, ModParticles.TEAR_GLINT);
            }
            sound(player, SoundEvents.AMETHYST_BLOCK_RESONATE, 1.45f);
        }
        return true;
    }

    private static boolean ally(ServerPlayer player, LivingEntity target) {
        if (PantheonTemple.isTemple(player.level())) {
            return target instanceof ServerPlayer ally && PantheonCombat.fighter(player) && PantheonCombat.fighter(ally);
        }
        return player.isAlliedTo(target) || target instanceof OwnableEntity own && player.getUUID().equals(own.getOwnerUUID());
    }

    private static boolean cleanse(ServerPlayer player, boolean apply) {
        var effects = player.getActiveEffects().stream()
                .filter(effect -> BookSkillEffects.canCleanse(player, effect))
                .map(MobEffectInstance::getEffect).toList();
        if (effects.isEmpty()) return false;
        if (apply) {
            effects.forEach(player::removeEffect);
            sparkle(player, ModParticles.TEAR_GLINT);
            sound(player, SoundEvents.AMETHYST_BLOCK_CHIME, 1.45f);
        }
        return true;
    }

    static void sparkle(LivingEntity target, SimpleParticleType particle) {
        ServerLevel level = (ServerLevel) target.level();
        level.sendParticles(particle, target.getX(), target.getY() + target.getBbHeight() * .55,
                target.getZ(), 16, .35, .45, .35, .02);
    }

    private static void sound(Entity entity, SoundEvent sound, float pitch) {
        entity.level().playSound(null, entity.blockPosition(), sound, SoundSource.PLAYERS, .7f, pitch);
    }
}
