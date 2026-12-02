package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodAccess;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class BlackwoodTeleportMixin {
    @Inject(method = "randomTeleport", at = @At("HEAD"), cancellable = true)
    private void tearsofink$keepRandomTeleportOutside(double x, double y, double z, boolean particles, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerPlayer player && !BlackwoodAccess.allowed(player, player.serverLevel(), x, z)) cir.setReturnValue(false);
    }
}
