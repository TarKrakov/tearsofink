package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodWall;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Level.class)
abstract class BlackwoodBlockMixin {
    @Inject(method = "setBlock(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;II)Z", at = @At("HEAD"), cancellable = true)
    private void tearsofink$keepWall(BlockPos pos, BlockState state, int flags, int recursion, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerLevel level && !BlackwoodWall.allowsWrite(level, pos, state)) cir.setReturnValue(false);
    }

    @Inject(method = "destroyBlock(Lnet/minecraft/core/BlockPos;ZLnet/minecraft/world/entity/Entity;I)Z", at = @At("HEAD"), cancellable = true)
    private void tearsofink$keepWallDrops(BlockPos pos, boolean drops, Entity entity, int recursion, CallbackInfoReturnable<Boolean> cir) {
        if ((Object) this instanceof ServerLevel level && BlackwoodWall.protectedAt(level, pos)) cir.setReturnValue(false);
    }
}
