package com.tarkrakov.tearsofink.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.tarkrakov.tearsofink.entity.boss.BossDamageBudget;
import com.tarkrakov.tearsofink.pantheon.TrialBoss;
import com.tarkrakov.tearsofink.travel.CombatAttribution;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class BossDamageMixin {
    @Unique private BossDamageBudget tearsofink$damageBudget;

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void tearsofink$rejectInvalidDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof TrialBoss && !Float.isFinite(amount)) cir.setReturnValue(false);
    }

    // Only wrap the health write caused by damage, after armor, effects, absorption and the hurt cooldown.
    // The virtual call still runs the boss's phase thresholds and scripted lethal transition.
    @WrapOperation(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;setHealth(F)V"))
    private void tearsofink$limitBossHealthLoss(LivingEntity boss, float proposed, Operation<Void> original,
                                               @Local(argsOnly = true) DamageSource source) {
        if (!(boss instanceof TrialBoss) || !(boss.level() instanceof ServerLevel level)
                || source.is(DamageTypes.GENERIC_KILL)) {
            original.call(boss, proposed);
            return;
        }
        if (tearsofink$damageBudget == null) tearsofink$damageBudget = new BossDamageBudget();
        Object explosion = CombatAttribution.explosionEpisode(source);
        if (explosion != null && !CombatAttribution.resolve(level, source, entity -> true).companion()) explosion = null;
        float before = boss.getHealth();
        float limited = tearsofink$damageBudget.limit(level.getServer().getTickCount(), before,
                boss.getMaxHealth(), proposed, explosion);
        if (limited >= before) return;
        double reserved = (double) before - limited;
        tearsofink$damageBudget.account(reserved, explosion);
        try {
            original.call(boss, limited);
        } finally {
            // A phase transition can keep the boss above the proposed health.
            double lost = Math.max(0, (double) before - boss.getHealth());
            tearsofink$damageBudget.account(Math.min(0, lost - reserved), explosion);
        }
    }
}
