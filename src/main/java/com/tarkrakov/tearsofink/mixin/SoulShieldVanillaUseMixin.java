package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.weapon.shield.ShieldStance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Vanilla 1.21.1 hardcodes Items.SHIELD for wear and axe disable. */
@Mixin(Player.class)
abstract class SoulShieldVanillaUseMixin {
    @WrapOperation(method = "hurtCurrentlyUsedShield", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;is(Lnet/minecraft/world/item/Item;)Z"))
    private boolean tearsofink$wearSoulShield(ItemStack stack, Item vanillaShield, Operation<Boolean> original) {
        return original.call(stack, vanillaShield) || ShieldStance.usesSingleBlockRules((Player) (Object) this);
    }

    @WrapOperation(method = "disableShield", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;addCooldown(Lnet/minecraft/world/item/Item;I)V"))
    private void tearsofink$disableUsedShield(ItemCooldowns cooldowns, Item vanillaShield, int ticks,
                                             Operation<Void> original) {
        Player player = (Player) (Object) this;
        Item item = ShieldStance.usesSingleBlockRules(player) ? player.getUseItem().getItem() : vanillaShield;
        original.call(cooldowns, item, ticks);
    }
}
