package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodWall;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.piston.PistonStructureResolver;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(PistonStructureResolver.class)
abstract class BlackwoodPistonMixin {
    @Shadow @Final private Level level;
    @Shadow public abstract List<BlockPos> getToPush();
    @Shadow public abstract List<BlockPos> getToDestroy();

    @Inject(method = "resolve", at = @At("RETURN"), cancellable = true)
    private void tearsofink$keepMasonry(CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue() || !(level instanceof ServerLevel server)) return;
        if (getToPush().stream().anyMatch(pos -> BlackwoodWall.protectedAt(server, pos))
                || getToDestroy().stream().anyMatch(pos -> BlackwoodWall.protectedAt(server, pos))) cir.setReturnValue(false);
    }
}
