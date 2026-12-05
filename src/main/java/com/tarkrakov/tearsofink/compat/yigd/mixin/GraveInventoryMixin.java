package com.tarkrakov.tearsofink.compat.yigd.mixin;

import com.b1n_ry.yigd.components.InventoryComponent;
import com.b1n_ry.yigd.data.DeathContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.compat.yigd.SanctuaryGraves;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = InventoryComponent.class, remap = false)
abstract class GraveInventoryMixin {
    @WrapOperation(method = "onDeath", at = @At(value = "INVOKE",
            target = "Lcom/b1n_ry/yigd/data/DeathContext;deathPos()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 tearsOfInk$moveConfiguredDrops(DeathContext death, Operation<Vec3> original) {
        return SanctuaryGraves.dropPosition(death.world(), original.call(death));
    }
}
