package com.tarkrakov.tearsofink.item;

import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
public abstract class ArmorTestLevelMixin {
    @Inject(method = "dimension", at = @At("HEAD"), cancellable = true)
    private void tearsofink$testLandsRules(CallbackInfoReturnable<ResourceKey<Level>> info) {
        if ((Object) this == ArmorProgressionGameTests.landsFixture) info.setReturnValue(ModDimensions.INK_LANDS);
    }
}
