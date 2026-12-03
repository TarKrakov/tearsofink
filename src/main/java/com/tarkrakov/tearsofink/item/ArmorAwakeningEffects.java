package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.weapon.forge.Awakening;
import com.tarkrakov.tearsofink.weapon.forge.Gear;
import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class ArmorAwakeningEffects {
    private static final List<EquipmentSlot> SLOTS = List.of(
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private ArmorAwakeningEffects() {}

    private static boolean active(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && ModDimensions.hasLandsRules(player.level()) && InkPowers.get(player).inside();
    }

    private static float part(ItemStack stack, EquipmentSlot slot, Awakening property) {
        if (!(stack.getItem() instanceof OrdinaryArmorItem armor) || armor.getEquipmentSlot() != slot) return 0;
        var installed = Awakening.get(stack, 0);
        return installed != null && installed.awakening() == property ? property.value(stack, installed.level()) : 0;
    }

    public static float strength(LivingEntity entity, Awakening property) {
        if (!(entity instanceof ServerPlayer player) || !active(player)
                || !property.armorOnly() || property == Awakening.PRESERVATION) return 0;
        float sum = 0;
        for (EquipmentSlot slot : SLOTS) sum += part(player.getItemBySlot(slot), slot, property);
        return Math.min(property.armorCap(), sum);
    }

    public static boolean physical(DamageSource source) {
        return !source.is(DamageTypeTags.BYPASSES_ARMOR) && !source.is(DamageTypeTags.BYPASSES_EFFECTS);
    }

    public static float reduceDamage(LivingEntity target, DamageSource source, float damage) {
        if (!(target instanceof ServerPlayer) || damage <= 0 || !physical(source)
                || source.getEntity() instanceof TrialBoss || source.getEntity() == target) return damage;
        if (source.is(DamageTypeTags.IS_PROJECTILE) && source.getDirectEntity() instanceof Projectile) {
            return damage * (1 - strength(target, Awakening.DEFLECTION));
        }
        if (!Gear.isWeaponWaveOrRangedSkill(source) && source.getEntity() instanceof LivingEntity
                && source.getEntity() == source.getDirectEntity()
                && (source.is(DamageTypes.MOB_ATTACK) || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO)
                || source.is(DamageTypes.PLAYER_ATTACK))) {
            return damage * (1 - strength(target, Awakening.GUARD));
        }
        return damage;
    }

    public static int shorten(LivingEntity target, Awakening property, int duration) {
        if (duration <= 1) return duration;
        return Math.max(1, (int) Math.round(duration * (1d - strength(target, property))));
    }

    public static int wear(LivingEntity entity, ItemStack stack, EquipmentSlot slot, int damage) {
        if (damage <= 0 || !(entity instanceof ServerPlayer player)
                || player.getItemBySlot(slot) != stack || !active(player)) return damage;
        float protection = part(stack, slot, Awakening.PRESERVATION);
        if (protection <= 0) return damage;
        // Unbiased integer rounding before vanilla Unbreaking. One draw even for very large hits.
        double expected = damage * (1d - protection);
        int whole = (int) expected;
        return whole + (player.getRandom().nextDouble() < expected - whole ? 1 : 0);
    }
}
