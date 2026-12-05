package com.tarkrakov.tearsofink.compat.yigd.mixin;

import com.b1n_ry.yigd.components.GraveComponent;
import com.b1n_ry.yigd.components.RespawnComponent;
import com.b1n_ry.yigd.data.DeathContext;
import com.b1n_ry.yigd.data.DirectionalPos;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.tarkrakov.tearsofink.compat.yigd.ManagedGrave;
import com.tarkrakov.tearsofink.compat.yigd.SanctuaryGraves;
import com.tarkrakov.tearsofink.pantheon.PantheonTemple;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

@Mixin(value = GraveComponent.class, remap = false)
abstract class GraveComponentMixin implements ManagedGrave {
    @Unique private boolean tearsOfInk$managed;

    @Override public boolean tearsOfInk$isManaged() { return tearsOfInk$managed; }
    @Override public void tearsOfInk$markManaged() { tearsOfInk$managed = true; }

    @Inject(method = "toNbt", at = @At("RETURN"))
    private void tearsOfInk$save(HolderLookup.Provider lookup, CallbackInfoReturnable<CompoundTag> cir) {
        if (tearsOfInk$managed) cir.getReturnValue().putBoolean("TearsOfInkSanctuaryGrave", true);
    }

    @Inject(method = "fromNbt", at = @At("RETURN"))
    private static void tearsOfInk$load(CompoundTag tag, HolderLookup.Provider lookup, MinecraftServer server,
                                        CallbackInfoReturnable<GraveComponent> cir) {
        if (cir.getReturnValue() != null && tag.getBoolean("TearsOfInkSanctuaryGrave")) {
            ((ManagedGrave) cir.getReturnValue()).tearsOfInk$markManaged();
        }
    }

    @WrapOperation(method = "generateOrDrop", at = @At(value = "INVOKE",
            target = "Lcom/b1n_ry/yigd/components/GraveComponent;findGravePos(Lnet/minecraft/core/Direction;)Lcom/b1n_ry/yigd/data/DirectionalPos;"))
    private DirectionalPos tearsOfInk$skipGraveyard(GraveComponent grave, Direction direction,
                                                  Operation<DirectionalPos> original, Direction facing,
                                                  DeathContext death, RespawnComponent respawn) {
        if (PantheonTemple.isTemple(death.world())) return new DirectionalPos(SanctuaryGraves.HUB, direction);
        return original.call(grave, direction);
    }

    @WrapOperation(method = "placeAndLoad", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private boolean tearsOfInk$deferPlacement(List<Runnable> tasks, Object task, Operation<Boolean> original,
                                              Direction direction, DeathContext death, BlockPos pos,
                                              ServerLevel level, RespawnComponent respawn) {
        if (!PantheonTemple.isTemple(death.world())) return original.call(tasks, task);
        SanctuaryGraves.enqueue((GraveComponent) (Object) this, death.player(), death.world(), respawn);
        return true;
    }

    @WrapOperation(method = {"generateOrDrop", "placeAndLoad"}, at = @At(value = "INVOKE",
            target = "Lcom/b1n_ry/yigd/data/DeathContext;deathPos()Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 tearsOfInk$moveConfiguredDrops(DeathContext death, Operation<Vec3> original) {
        return SanctuaryGraves.dropPosition(death.world(), original.call(death));
    }

    @WrapMethod(method = "replaceWithOld")
    private boolean tearsOfInk$restoreOriginal(BlockState replacement, boolean safety, Operation<Boolean> original) {
        return SanctuaryGraves.restore((GraveComponent) (Object) this, replacement, () -> original.call(replacement, safety));
    }

    @WrapMethod(method = "claim")
    private InteractionResult tearsOfInk$allowRemoval(ServerPlayer player, ServerLevel level, BlockState previous,
                                                       BlockPos pos, ItemStack tool, Operation<InteractionResult> original) {
        GraveComponent grave = (GraveComponent) (Object) this;
        if (grave.getWorld() != level || !grave.getPos().equals(pos)) return original.call(player, level, previous, pos, tool);
        return SanctuaryGraves.restore(grave, Blocks.AIR.defaultBlockState(),
                () -> original.call(player, level, previous, pos, tool));
    }
}
