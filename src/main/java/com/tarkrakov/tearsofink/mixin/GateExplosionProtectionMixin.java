package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.entity.patrol.BarricadeGates;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import com.tarkrakov.tearsofink.pantheon.PantheonCombat;
import com.tarkrakov.tearsofink.travel.CombatAttribution;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayList;
import java.util.List;

/** Remove authored gate cells before explosion loot/break handling, not after it. */
@Mixin(Explosion.class)
public abstract class GateExplosionProtectionMixin {
    @Shadow @Final private Level level;
    @Shadow @Final private DamageSource damageSource;
    @WrapMethod(method = "explode")
    private void tearsofink$identifyExplosion(Operation<Void> original) {
        CombatAttribution.duringExplosion((Explosion) (Object) this, damageSource, original::call);
    }

    @WrapOperation(method = "explode", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> tearsofink$filterBlastTargets(Level world, Entity source, AABB area,
                                                       Operation<List<Entity>> original) {
        List<Entity> targets = original.call(world, source, area);
        if (!PantheonTemple.isTemple(world) || world.isClientSide) return targets;
        Explosion explosion = (Explosion) (Object) this;
        var allowed = new ArrayList<>(targets);
        allowed.removeIf(target -> !PantheonCombat.permitsExplosion(target, damageSource, explosion.center()));
        return allowed;
    }

    @Inject(method="finalizeExplosion",at=@At("HEAD"))
    private void tearsofink$shieldGate(boolean particles,CallbackInfo ci) {
        ((Explosion)(Object)this).getToBlow().removeIf(pos->BarricadeGates.protectedAt(level,pos)
                || PantheonTemple.protectedAt(level, pos));
    }
}
