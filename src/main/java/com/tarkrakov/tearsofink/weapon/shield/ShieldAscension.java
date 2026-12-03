package com.tarkrakov.tearsofink.weapon.shield;

import com.mojang.serialization.Codec;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.weapon.SoulShieldItem;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Permanent shield tiers, independent of weapon sharpness and awakenings. */
public enum ShieldAscension {
    DIM(0, 0, 1, 1, 1),
    CONTRASTED(4, 0, 1.15, .95f, 1.10f),
    RUBRICS(8, 1, 1.30, .90f, 1.20f);

    public static final DataComponentType<Integer> TIER = Registry.register(
            BuiltInRegistries.DATA_COMPONENT_TYPE, TearsOfInk.id("shield_tier"),
            DataComponentType.<Integer>builder().persistent(Codec.intRange(0, 2))
                    .networkSynchronized(ByteBufCodecs.VAR_INT).build());
    private static final ShieldAscension[] TIERS = values();

    public final int pigment, sigils;
    public final float blockMultiplier, attackMultiplier;
    private final double durabilityMultiplier;

    ShieldAscension(int pigment, int sigils, double durabilityMultiplier, float blockMultiplier, float attackMultiplier) {
        this.pigment = pigment;
        this.sigils = sigils;
        this.durabilityMultiplier = durabilityMultiplier;
        this.blockMultiplier = blockMultiplier;
        this.attackMultiplier = attackMultiplier;
    }

    public static ShieldAscension of(ItemStack stack) {
        return TIERS[Math.clamp(stack.getOrDefault(TIER, 0), 0, TIERS.length - 1)];
    }

    public ShieldAscension next() {
        return this == RUBRICS ? null : TIERS[ordinal() + 1];
    }

    public void apply(ItemStack stack) {
        if (!(stack.getItem() instanceof SoulShieldItem shield)) return;
        var previous = of(stack);
        int oldMax = Math.max(1, stack.getMaxDamage());
        int maxDamage = (int) Math.round(shield.getDefaultInstance().getMaxDamage() * durabilityMultiplier);
        int damage = Math.clamp((int) Math.round((double) stack.getDamageValue() / oldMax * maxDamage), 0, maxDamage - 1);
        var modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            var oldAttack = attackModifier(shield, previous);
            var newAttack = attackModifier(shield, this);
            var entries = modifiers.modifiers().stream().map(entry ->
                    entry.attribute().equals(Attributes.ATTACK_DAMAGE) && entry.slot() == EquipmentSlotGroup.MAINHAND
                            && entry.modifier().equals(oldAttack)
                            ? new ItemAttributeModifiers.Entry(entry.attribute(), newAttack, entry.slot()) : entry).toList();
            stack.set(DataComponents.ATTRIBUTE_MODIFIERS, new ItemAttributeModifiers(entries, modifiers.showInTooltip()));
        }
        stack.set(TIER, ordinal());
        stack.set(DataComponents.MAX_DAMAGE, maxDamage);
        stack.setDamageValue(damage);
    }

    private static AttributeModifier attackModifier(SoulShieldItem shield, ShieldAscension tier) {
        return new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID,
                shield.baseDamage() * tier.attackMultiplier - 1f, AttributeModifier.Operation.ADD_VALUE);
    }
}
