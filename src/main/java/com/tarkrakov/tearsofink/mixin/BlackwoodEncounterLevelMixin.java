package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodBattleBoundary;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class BlackwoodEncounterLevelMixin {
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void tearsofink$protectGateFromNewMobs(Entity entity, CallbackInfoReturnable<Boolean> cir) {
        if (BlackwoodBattleBoundary.rejectsSpawn((ServerLevel) (Object) this, entity)) cir.setReturnValue(false);
    }

    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true)
    private void tearsofink$keepMobsOutOfBattle(Entity entity, CallbackInfo ci) {
        if (!BlackwoodBattleBoundary.mayTick((ServerLevel) (Object) this, entity)) ci.cancel();
    }

    @Inject(method = "tickPassenger", at = @At("HEAD"), cancellable = true)
    private void tearsofink$keepPassengersOutOfBattle(Entity vehicle, Entity passenger, CallbackInfo ci) {
        if (!BlackwoodBattleBoundary.mayTick((ServerLevel) (Object) this, passenger)) ci.cancel();
    }
}
