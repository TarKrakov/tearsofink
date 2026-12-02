package com.tarkrakov.tearsofink.mixin;

import com.tarkrakov.tearsofink.world.blackwood.BlackwoodAccess;
import net.minecraft.network.protocol.game.ClientboundMoveVehiclePacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundMoveVehiclePacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.entity.RelativeMovement;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class BlackwoodMovementMixin {
    @Shadow public ServerPlayer player;
    @Shadow public abstract void teleport(double x, double y, double z, float yaw, float pitch);

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true)
    private void tearsofink$stopCrossing(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (!player.server.isSameThread() || BlackwoodAccess.allowed(player, player.serverLevel(), packet.getX(player.getX()), packet.getZ(player.getZ()))) return;
        if (BlackwoodAccess.allowed(player, player.serverLevel(), player.getX(), player.getZ())) {
            teleport(player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        }
        BlackwoodAccess.refuse(player);
        ci.cancel();
    }

    @Inject(method = "handleMoveVehicle", at = @At("HEAD"), cancellable = true)
    private void tearsofink$stopMountedCrossing(ServerboundMoveVehiclePacket packet, CallbackInfo ci) {
        if (!player.server.isSameThread() || BlackwoodAccess.allowed(player, player.serverLevel(), packet.getX(), packet.getZ())) return;
        var root = player.getRootVehicle();
        if (root != player) player.connection.send(new ClientboundMoveVehiclePacket(root));
        BlackwoodAccess.refuse(player);
        ci.cancel();
    }

    @Inject(method = "teleport(DDDFFLjava/util/Set;)V", at = @At("HEAD"), cancellable = true)
    private void tearsofink$stopLocalTeleport(double x, double y, double z, float yaw, float pitch,
                                             Set<RelativeMovement> relative, CallbackInfo ci) {
        if (BlackwoodAccess.allowed(player, player.serverLevel(), x, z)) return;
        BlackwoodAccess.refuse(player);
        ci.cancel();
    }
}
