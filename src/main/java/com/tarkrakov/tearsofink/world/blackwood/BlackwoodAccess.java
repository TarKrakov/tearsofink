package com.tarkrakov.tearsofink.world.blackwood;

import com.tarkrakov.tearsofink.world.ModDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;

/** A horizontal story boundary applies at every altitude and preserves outward travel. */
public final class BlackwoodAccess {
    private BlackwoodAccess() {}

    public static boolean allowed(ServerPlayer player, ServerLevel target, double x, double z) {
        var world = BlackwoodWall.world(target);
        return world == null || world.plan.distance(x, z) > 0 || player.isCreative() || player.isSpectator()
                || player.hasPermissions(2) || BlackwoodEncounter.opened(target);
    }

    public static void refuse(ServerPlayer player) {
        player.displayClientMessage(Component.translatable("message.tears-of-ink.blackwood_closed"), true);
    }

    public static Vec3 safeOutside(ServerPlayer player, ServerLevel target, double x, double z) {
        var world = BlackwoodWall.world(target);
        if (world == null) return player.position();
        var gate = world.plan.gates().stream().min(Comparator.comparingDouble(g -> Vec3.atCenterOf(g.front()).distanceToSqr(x, g.front().getY(), z))).orElseThrow();
        BlockPos at = gate.front().relative(gate.outward(), 20);
        target.getChunkAt(at);
        if (!target.noCollision(player, player.getBoundingBox().move(Vec3.atBottomCenterOf(at).subtract(player.position())))) {
            return ModDimensions.onGround(target, at.getX(), at.getZ());
        }
        return Vec3.atBottomCenterOf(at);
    }

    static void tick(BlackwoodWall.World world) {
        for (var player : world.level.players()) recover(player);
    }

    static void recover(ServerPlayer player) {
        var level = player.serverLevel();
        if (!player.isAlive() || allowed(player, level, player.getX(), player.getZ())) return;
        Vec3 outside = safeOutside(player, level, player.getX(), player.getZ());
        player.stopRiding();
        player.connection.teleport(outside.x, outside.y, outside.z, player.getYRot(), player.getXRot());
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        refuse(player);
    }
}
