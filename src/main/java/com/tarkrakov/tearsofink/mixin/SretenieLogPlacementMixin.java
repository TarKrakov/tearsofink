package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.entity.SreteniePlacedLogs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
abstract class SretenieLogPlacementMixin {
    @Inject(method = "placeBlock", at = @At("RETURN"))
    private void tearsofink$protectPlayerPlacedLogs(BlockPlaceContext context, BlockState state,
                                                   CallbackInfoReturnable<Boolean> result) {
        if (result.getReturnValueZ() && context.getPlayer() != null && context.getLevel() instanceof ServerLevel level)
            SreteniePlacedLogs.placed(level, context.getClickedPos(), state);
    }
}
