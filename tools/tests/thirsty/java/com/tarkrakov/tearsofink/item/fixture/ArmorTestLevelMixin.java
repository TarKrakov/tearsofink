package com.tarkrakov.tearsofink.item.fixture;

import com.tarkrakov.tearsofink.item.ArmorProgressionGameTests;
import com.tarkrakov.tearsofink.weapon.shield.ShieldBlockGameTests;
import com.tarkrakov.tearsofink.skill.BookSkillGameTests;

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
        var fixture = ShieldBlockGameTests.dimensionFor(this);
        if (fixture != null) info.setReturnValue(fixture);
        else if (ArmorProgressionGameTests.isLandsFixture(this) || BookSkillGameTests.isLandsFixture(this)) info.setReturnValue(ModDimensions.INK_LANDS);
    }
}
