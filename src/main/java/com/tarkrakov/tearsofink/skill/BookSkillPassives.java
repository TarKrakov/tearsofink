package com.tarkrakov.tearsofink.skill;

import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.particle.ModParticles;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class BookSkillPassives {
    private static final float LOW_HEALTH = .25f;
    private static final int LOW_HEALTH_BUFF_TICKS = 100;
    private static final AttributeModifier PREDATOR_SPEED = modifier("predator_speed", .12);
    private static final AttributeModifier AGONY_SPEED = modifier("agony_speed", .18);
    private static final AttributeModifier AGONY_ATTACK = modifier("agony_attack", .12);
    private static final AttributeModifier SNEAK_SPEED = new AttributeModifier(TearsOfInk.id("weightlessness_sneak"),
            .10, AttributeModifier.Operation.ADD_VALUE);

    private BookSkillPassives() {}

    static void init() {
        ServerLivingEntityEvents.AFTER_DEATH.register((target, source) -> {
            if (source.getEntity() instanceof ServerPlayer player && ModSkills.PREDATOR_TRAIL.availableTo(player)
                    && BookSkillActions.hostile(player, target)) {
                ModSkills.PREDATOR_TRAIL.startTimer(player);
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                boolean agony = buffActive(player, ModSkills.AGONY);
                update(player, Attributes.MOVEMENT_SPEED, AGONY_SPEED, agony);
                update(player, Attributes.MOVEMENT_SPEED, PREDATOR_SPEED, !agony
                        && ModSkills.PREDATOR_TRAIL.availableTo(player) && ModSkills.PREDATOR_TRAIL.timeLeft(player) > 0);
                update(player, Attributes.ATTACK_SPEED, AGONY_ATTACK, agony);
                update(player, Attributes.SNEAKING_SPEED, SNEAK_SPEED, ModSkills.WEIGHTLESSNESS.availableTo(player));
                BookSkillEffects.tick(player);
            }
        });
    }

    /** Called after an actual health change, including damage that bypasses absorption. */
    public static void healthChanged(ServerPlayer player, float previous) {
        float health = player.getHealth();
        if (health <= 0 || previous <= health) return;
        float threshold = player.getMaxHealth() * LOW_HEALTH;
        if (previous < threshold || health >= threshold) return;
        if (trigger(player, ModSkills.AGONY)) BookSkillActions.sparkle(player, ModParticles.INK_SPARK);
        if (trigger(player, ModSkills.LAST_BASTION)) BookSkillActions.sparkle(player, ModParticles.TEAR_GLINT);
    }

    public static float reduceDamage(ServerPlayer player, DamageSource source, float damage) {
        if (source.is(DamageTypeTags.IS_FALL) && ModSkills.WEIGHTLESSNESS.availableTo(player)) return damage * .4f;
        if (!source.is(DamageTypeTags.BYPASSES_EFFECTS) && !source.is(DamageTypeTags.BYPASSES_RESISTANCE)
                && !player.hasEffect(MobEffects.DAMAGE_RESISTANCE) && buffActive(player, ModSkills.LAST_BASTION)) {
            return damage * .8f;
        }
        return damage;
    }

    private static boolean trigger(ServerPlayer player, BookSkill skill) {
        if (!skill.availableTo(player) || skill.timeLeft(player) > 0) return false;
        skill.startTimer(player);
        return true;
    }

    private static boolean buffActive(ServerPlayer player, BookSkill skill) {
        return skill.availableTo(player) && skill.timeLeft(player) > skill.cooldownTicks() - LOW_HEALTH_BUFF_TICKS;
    }

    private static AttributeModifier modifier(String id, double amount) {
        return new AttributeModifier(TearsOfInk.id(id), amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void update(ServerPlayer player, Holder<Attribute> attribute, AttributeModifier modifier, boolean enabled) {
        var instance = player.getAttribute(attribute);
        if (instance == null || enabled == instance.hasModifier(modifier.id())) return;
        if (enabled) instance.addTransientModifier(modifier);
        else instance.removeModifier(modifier.id());
    }
}
