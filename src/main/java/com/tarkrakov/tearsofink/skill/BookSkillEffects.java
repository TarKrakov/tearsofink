package com.tarkrakov.tearsofink.skill;

import com.mojang.serialization.Codec;
import com.tarkrakov.tearsofink.TearsOfInk;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.weapon.WeaponAbilities;
import com.tarkrakov.tearsofink.world.blackwood.BlackwoodBattleBoundary;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TraceableEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class BookSkillEffects {
    private static final Set<Holder<MobEffect>> ORDINARY = Set.of(
            MobEffects.POISON, MobEffects.WITHER, MobEffects.WEAKNESS, MobEffects.MOVEMENT_SLOWDOWN,
            MobEffects.DIG_SLOWDOWN, MobEffects.CONFUSION, MobEffects.BLINDNESS, MobEffects.HUNGER,
            MobEffects.LEVITATION, MobEffects.UNLUCK);
    // Tick with the recipient's effects. Their remaining duration also freezes while the player is offline.
    private static final AttachmentType<Map<ResourceLocation, Integer>> PROTECTED = AttachmentRegistry
            .<Map<ResourceLocation, Integer>>builder()
            .persistent(Codec.unboundedMap(ResourceLocation.CODEC, Codec.INT))
            .buildAndRegister(TearsOfInk.id("protected_book_effects"));

    private BookSkillEffects() {}

    static boolean canCleanse(ServerPlayer player, MobEffectInstance effect) {
        if (!ORDINARY.contains(effect.getEffect()) || techniqueSlowdown(effect)) return false;
        if (effect.getEffect().equals(MobEffects.MOVEMENT_SLOWDOWN) && WeaponAbilities.MERCY.isActive(player)) return false;
        var protection = player.getAttached(PROTECTED);
        return protection == null || !protection.containsKey(effectId(effect.getEffect()));
    }

    private static boolean fromBoss(Entity source) {
        return source instanceof TrialBoss || source instanceof TraceableEntity traced && traced.getOwner() instanceof TrialBoss;
    }

    public static boolean shortenWithSkill(ServerPlayer player, MobEffectInstance effect, Entity source) {
        return ModSkills.TEMPERED_SPIRIT.availableTo(player) && ORDINARY.contains(effect.getEffect())
                && !fromBoss(source) && !techniqueSlowdown(effect);
    }

    private static boolean techniqueSlowdown(MobEffectInstance effect) {
        // Mercy and Cleave use short, invisible Slowness as part of their actions.
        return effect.getEffect().equals(MobEffects.MOVEMENT_SLOWDOWN) && effect.getAmplifier() > 0
                && !effect.isVisible() && !effect.showIcon() && effect.getDuration() > 0
                && effect.getDuration() <= WeaponAbilities.CleaveAbility.WINDUP_TICKS;
    }

    public static void protectBossEffect(ServerPlayer player, MobEffectInstance effect, Entity source) {
        if (!ORDINARY.contains(effect.getEffect()) || !fromBoss(source) || !player.hasEffect(effect.getEffect())
                || !player.canBeAffected(effect) || !PantheonCombat.permitsInteraction(player, source)
                || BlackwoodBattleBoundary.blocksAttack(player, source)) return;
        // A shorter boss effect can end up hidden behind a stronger debuff of the same type.
        int ticks = effect.isInfiniteDuration() || effect.getDuration() == Integer.MAX_VALUE
                ? Integer.MAX_VALUE : effect.getDuration() + 1;
        var old = player.getAttached(PROTECTED);
        var protection = old == null ? new HashMap<ResourceLocation, Integer>() : new HashMap<>(old);
        protection.merge(effectId(effect.getEffect()), ticks, Math::max);
        player.setAttached(PROTECTED, Map.copyOf(protection));
    }

    static void tick(ServerPlayer player) {
        var old = player.getAttached(PROTECTED);
        if (old == null) return;
        var remaining = new HashMap<ResourceLocation, Integer>();
        old.forEach((effect, ticks) -> {
            if (ticks > 1 && BuiltInRegistries.MOB_EFFECT.getHolder(effect)
                    .filter(player::hasEffect).isPresent()) remaining.put(effect, ticks == Integer.MAX_VALUE ? ticks : ticks - 1);
        });
        if (remaining.isEmpty()) player.removeAttached(PROTECTED);
        else player.setAttached(PROTECTED, Map.copyOf(remaining));
    }

    private static ResourceLocation effectId(Holder<MobEffect> effect) {
        return effect.unwrapKey().orElseThrow().location();
    }
}
