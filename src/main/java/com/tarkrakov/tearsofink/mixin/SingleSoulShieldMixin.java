package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.ink.InkPowers;
import com.tarkrakov.tearsofink.vow.SoulFeats;
import com.tarkrakov.tearsofink.vow.SoulRank;
import com.tarkrakov.tearsofink.weapon.SoulShieldItem;
import com.tarkrakov.tearsofink.weapon.ranged.RangedCombat;
import com.tarkrakov.tearsofink.weapon.shield.ShieldStance;
import com.tarkrakov.tearsofink.weapon.shield.ShieldTuning;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
abstract class SingleSoulShieldMixin {
    @Shadow
    protected float lastHurt;

    @WrapOperation(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;isDamageSourceBlocked(Lnet/minecraft/world/damagesource/DamageSource;)Z"))
    private boolean tearsofink$payForSingleBlock(LivingEntity target, DamageSource source, Operation<Boolean> original,
                                                DamageSource incoming, float damage) {
        boolean blocked = original.call(target, source);
        if (!blocked || !(target instanceof ServerPlayer player) || !ShieldStance.usesSingleBlockRules(player))
            return blocked;

        var hand = player.getUsedItemHand();
        var stack = player.getUseItem();
        if (stack != player.getItemInHand(hand) || hand == InteractionHand.OFF_HAND && RangedCombat.blocksOffhand(player))
            return false;

        // Vanilla decides and wears the shield before the damage cooldown. If the
        // unblocked hit was already too weak to get through that cooldown, there is
        // no Soul cost. A stronger hit still needs payment to prevent its damage.
        if (player.invulnerableTime > 10 && !source.is(DamageTypeTags.BYPASSES_COOLDOWN)) {
            float unblocked = damage;
            if (source.is(DamageTypeTags.IS_FREEZING) && player.getType().is(EntityTypeTags.FREEZE_HURTS_EXTRA_TYPES))
                unblocked *= 5;
            if (source.is(DamageTypeTags.DAMAGES_HELMET) && !player.getItemBySlot(EquipmentSlot.HEAD).isEmpty())
                unblocked *= .75f;
            if (unblocked <= lastHurt) return true;
        }

        // Lands always charge the stored Soul even during the short inside sync window.
        if (player.getAbilities().instabuild) return true;
        var data = InkPowers.get(player);
        var shield = (SoulShieldItem) stack.getItem();
        float price = ShieldTuning.blockPrice(damage, shield.blockCost(stack), SoulRank.active(player));
        if (data.soul() < price) {
            player.stopUsingItem();
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1f, .8f);
            return false;
        }
        InkPowers.update(player, data.withSoul(data.soul() - price));
        SoulFeats.onBlock(player, source, damage, false);
        return true;
    }
}
