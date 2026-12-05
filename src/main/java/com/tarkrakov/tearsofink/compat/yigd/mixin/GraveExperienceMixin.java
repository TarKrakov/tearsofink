package com.tarkrakov.tearsofink.compat.yigd.mixin;

import com.b1n_ry.yigd.components.ExpComponent;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = ExpComponent.class, remap = false)
abstract class GraveExperienceMixin {
    // The Sanctuary already copies exact XP on respawn and suppresses vanilla experience drops.
    @Inject(method = "getTotalExperience", at = @At("HEAD"), cancellable = true)
    private void tearsOfInk$excludeKeptExperience(ServerPlayer player, CallbackInfoReturnable<Double> cir) {
        if (PantheonTemple.isTemple(player.level())) cir.setReturnValue(0.0);
    }

    @Inject(method = "clearXp", at = @At("HEAD"), cancellable = true)
    private static void tearsOfInk$keepSanctuaryExperience(ServerPlayer player, CallbackInfo ci) {
        if (PantheonTemple.isTemple(player.level())) ci.cancel();
    }
}
