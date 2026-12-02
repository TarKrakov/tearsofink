package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.RelativeMovement;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Set;

@Mixin(ServerPlayer.class)
abstract class BlackwoodPlayerMixin {
    @Inject(method = "teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", at = @At("HEAD"), cancellable = true)
    private void tearsofink$checkDestination(ServerLevel target, double x, double y, double z, Set<RelativeMovement> relative,
                                             float yaw, float pitch, CallbackInfoReturnable<Boolean> cir) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (BlackwoodAccess.allowed(player, target, x, z)) return;
        BlackwoodAccess.refuse(player);
        cir.setReturnValue(false);
    }

    @ModifyVariable(method = "changeDimension", at = @At("HEAD"), argsOnly = true)
    private DimensionTransition tearsofink$keepPortalOutside(DimensionTransition transition) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        var pos = transition.pos();
        if (BlackwoodAccess.allowed(player, transition.newLevel(), pos.x, pos.z)) return transition;
        var outside = BlackwoodAccess.safeOutside(player, transition.newLevel(), pos.x, pos.z);
        return new DimensionTransition(transition.newLevel(), outside, Vec3.ZERO,
                transition.yRot(), transition.xRot(), transition.missingRespawnBlock(), transition.postDimensionTransition());
    }
}
