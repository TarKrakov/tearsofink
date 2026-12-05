package com.tarkrakov.tearsofink.compat.yigd.mixin;

import com.b1n_ry.yigd.block.entity.GraveBlockEntity;
import com.tarkrakov.tearsofink.compat.yigd.YigdIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = GraveBlockEntity.class, remap = false)
abstract class GraveBlockEntityMixin {
    @Inject(method = "onBroken", at = @At("HEAD"), cancellable = true)
    private void tearsOfInk$relocating(CallbackInfo ci) {
        GraveBlockEntity grave = (GraveBlockEntity) (Object) this;
        if (YigdIntegration.relocating(grave.getLevel(), grave.getBlockPos())) ci.cancel();
    }
}
