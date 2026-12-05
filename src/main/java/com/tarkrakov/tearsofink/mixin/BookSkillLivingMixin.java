package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tarkrakov.tearsofink.item.ArmorAwakeningEffects;
import com.tarkrakov.tearsofink.skill.BookSkillEffects;
import com.tarkrakov.tearsofink.skill.BookSkillPassives;
import com.tarkrakov.tearsofink.weapon.forge.Awakening;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class BookSkillLivingMixin {
    @WrapMethod(method = "setHealth")
    private void tearsofink$trackHealthThreshold(float health, Operation<Void> original) {
        if ((Object) this instanceof ServerPlayer player) {
            float previous = player.getHealth();
            original.call(health);
            BookSkillPassives.healthChanged(player, previous);
        } else {
            original.call(health);
        }
    }

    @ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
    private float tearsofink$applySkillProtection(float damage, DamageSource source, float incoming) {
        return (Object) this instanceof ServerPlayer player
                ? BookSkillPassives.reduceDamage(player, source, damage) : damage;
    }

    @WrapMethod(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z")
    private boolean tearsofink$adjustEffect(MobEffectInstance effect, Entity source, Operation<Boolean> original) {
        LivingEntity recipient = (LivingEntity) (Object) this;
        boolean tempered = recipient instanceof ServerPlayer player && BookSkillEffects.shortenWithSkill(player, effect, source);
        MobEffectInstance adjusted = tearsofink$duration(recipient, effect, tempered);
        boolean added = original.call(adjusted, source);
        if (recipient instanceof ServerPlayer player) BookSkillEffects.protectBossEffect(player, adjusted, source);
        return added;
    }

    private static MobEffectInstance tearsofink$duration(LivingEntity recipient, MobEffectInstance effect, boolean tempered) {
        int base = effect.getDuration();
        int duration = effect.getEffect().equals(MobEffects.MOVEMENT_SLOWDOWN)
                ? ArmorAwakeningEffects.shorten(recipient, Awakening.UNYIELDING, base) : base;
        // The stronger reduction wins when both the armor awakening and the skill apply.
        if (tempered && base > 1) duration = Math.min(duration, Math.round(base * .75f));
        MobEffectInstance hidden = ((MobEffectInstanceAccessor) (Object) effect).tearsofink$hiddenEffect();
        MobEffectInstance shortenedHidden = tempered && hidden != null ? tearsofink$duration(recipient, hidden, true) : hidden;
        if (duration == base && shortenedHidden == hidden) return effect;
        return new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier(),
                effect.isAmbient(), effect.isVisible(), effect.showIcon(), shortenedHidden);
    }
}
