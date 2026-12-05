package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.tarkrakov.tearsofink.travel.PetTravel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Entity.class)
abstract class PetTravelDimensionMixin {
    // Vanilla creates and restores the destination entity, then removes the source before its void
    // addDuringTeleport call. Keep the source until the destination actually accepts the UUID.
    @WrapOperation(method = "changeDimension", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;removeAfterChangingDimensions()V"))
    private void tearsofink$deferRemoval(Entity entity, Operation<Void> original,
                                         @Share("worldTransferRemoval") LocalRef<Operation<Void>> removal) {
        if (PetTravel.transferring(entity)) removal.set(original);
        else original.call(entity);
    }

    @WrapOperation(method = "changeDimension", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;addDuringTeleport(Lnet/minecraft/world/entity/Entity;)V"))
    private void tearsofink$commitRemoval(ServerLevel target, Entity moved, Operation<Void> original,
                                          @Share("worldTransferRemoval") LocalRef<Operation<Void>> removal) {
        try {
            original.call(target, moved);
        } finally {
            Entity source = (Entity) (Object) this;
            if (removal.get() != null && target.getEntity(source.getUUID()) == moved) removal.get().call(source);
        }
    }

    @ModifyReturnValue(method = "changeDimension", at = @At("RETURN"))
    private Entity tearsofink$reportRejectedTransfer(Entity result,
                                                    @Share("worldTransferRemoval") LocalRef<Operation<Void>> removal) {
        return removal.get() != null && !((Entity) (Object) this).isRemoved() ? null : result;
    }
}
