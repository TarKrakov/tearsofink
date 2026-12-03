package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.tarkrakov.tearsofink.item.ArmorAwakeningEffects;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.weapon.forge.Awakening;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.weapon.forge.Gear;
import com.tarkrakov.tearsofink.world.ModDimensions;
import com.tarkrakov.tearsofink.world.VanillaArmorPenalty;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class PlayerArmorMixin {
	@Mixin(LivingEntity.class)
	public interface EquippedArmor {
		@Invoker("getLastArmorItem")
		ItemStack tearsofink$getAppliedArmor(EquipmentSlot slot);
	}

	@Inject(method = "handleEquipmentChanges", at = @At("TAIL"))
	private void tearsofink$scaleEquipmentArmor(CallbackInfo ci) {
		if ((Object) this instanceof ServerPlayer player) {
			VanillaArmorPenalty.update(player);
		}
	}

	// Ваниль передаёт в формулу целое getArmorValue(). Для нашей брони и D-043 нужны дробные очки.
	@WrapOperation(method = "getDamageAfterArmorAbsorb", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(Lnet/minecraft/world/entity/LivingEntity;FLnet/minecraft/world/damagesource/DamageSource;FF)F"))
	private float tearsofink$useFractionalProtection(LivingEntity entity, float damage, DamageSource source,
													 float armor, float toughness, Operation<Float> original) {
		if (entity instanceof ServerPlayer player && (ModDimensions.hasLandsRules(player.level())
				|| player.getInventory().armor.stream().anyMatch(Gear::isModItem))) {
			armor = (float) player.getAttributeValue(Attributes.ARMOR);
		}
		return original.call(entity, damage, source, armor, toughness);
	}

	@ModifyReturnValue(method = "getDamageAfterMagicAbsorb", at = @At("RETURN"))
	private float tearsofink$reducePhysicalDamage(float damage, DamageSource source, float original) {
		return ArmorAwakeningEffects.reduceDamage((LivingEntity) (Object) this, source, damage);
	}

	@WrapOperation(method = "hurt", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/entity/LivingEntity;knockback(DDD)V"))
	private void tearsofink$braceAgainstHit(LivingEntity target, double strength, double x, double z,
										   Operation<Void> original, DamageSource source, float damage) {
		if (ArmorAwakeningEffects.physical(source) && !(source.getEntity() instanceof TrialBoss)) {
			strength *= 1 - ArmorAwakeningEffects.strength(target, Awakening.BRACING);
		}
		original.call(target, strength, x, z);
	}

	@ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
			at = @At("HEAD"), argsOnly = true)
	private MobEffectInstance tearsofink$shortenSlowness(MobEffectInstance effect) {
		if (!effect.getEffect().equals(MobEffects.MOVEMENT_SLOWDOWN)) return effect;
		int duration = ArmorAwakeningEffects.shorten((LivingEntity) (Object) this,
				Awakening.UNYIELDING, effect.getDuration());
		if (duration == effect.getDuration()) return effect;
		return new MobEffectInstance(effect.getEffect(), duration, effect.getAmplifier(),
				effect.isAmbient(), effect.isVisible(), effect.showIcon(),
				((MobEffectInstanceAccessor) (Object) effect).tearsofink$hiddenEffect());
	}

	@WrapOperation(method = "doHurtEquipment", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
	private void tearsofink$preserveArmor(ItemStack stack, int damage, LivingEntity wearer, EquipmentSlot slot,
										Operation<Void> original, DamageSource source, float incoming, EquipmentSlot[] slots) {
		if (ArmorAwakeningEffects.physical(source) && !source.is(DamageTypeTags.DAMAGES_HELMET)) {
			damage = ArmorAwakeningEffects.wear(wearer, stack, slot, damage);
		}
		if (damage > 0) original.call(stack, damage, wearer, slot);
	}
}
