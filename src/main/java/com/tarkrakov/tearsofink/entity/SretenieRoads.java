package com.tarkrakov.tearsofink.entity;

import com.tarkrakov.tearsofink.world.InkLandsLayout;
import com.tarkrakov.tearsofink.world.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

final class SretenieRoads {
    static final double INNER = InkLandsLayout.ROAD_END_RADIUS + 115;
    static final double MATERIALISE_MIN = 27.0;
    static final double MATERIALISE_MAX = 104.0;
    static final double VANISH = 190.0;
    private static final float HALF_BODY = SretenieEntity.WIDTH / 2;

    private SretenieRoads() {}

    static double outer(InkLandsLayout layout, int road) {
        double[] arrival = layout.arrivalPoint(road);
        return Math.hypot(arrival[0] - layout.center().getX(), arrival[1] - layout.center().getZ());
    }

    static Vec3 point(InkLandsLayout layout, int road, double progress, double offset, double y) {
        double[] center = layout.roadPoint(road, progress);
        double[] tangent = layout.roadDirection(road, progress);
        return new Vec3(center[0] - tangent[1] * offset, y, center[1] + tangent[0] * offset);
    }

    static boolean validRegion(ServerLevel level, InkLandsLayout layout, Vec3 point) {
        return layout.pick(Mth.floor(point.x), Mth.floor(point.z), null) != ModBiomes.TAR_LAKE
                && SretenieProtection.passable(level, layout, box(point));
    }

    static double projection(InkLandsLayout layout, int road, Vec3 position, double outer) {
        var center = layout.center();
        double radial = Math.hypot(position.x - center.getX(), position.z - center.getZ());
        double distance = Double.MAX_VALUE;
        double best = Mth.clamp(radial, INNER, outer);
        for (double t = best - 24; t <= Math.min(outer, radial + 24); t += 2) {
            if (t < INNER) continue;
            double[] p = layout.roadPoint(road, t);
            double squared = Mth.square(p[0] - position.x) + Mth.square(p[1] - position.z);
            if (squared < distance) {
                best = t;
                distance = squared;
            }
        }
        return best;
    }

    static double lateral(InkLandsLayout layout, int road, double progress, Vec3 position) {
        double[] p = layout.roadPoint(road, progress);
        double[] tangent = layout.roadDirection(road, progress);
        return (position.z - p[1]) * tangent[0] - (position.x - p[0]) * tangent[1];
    }

    static AABB box(Vec3 point) {
        return new AABB(point.x - HALF_BODY, point.y, point.z - HALF_BODY,
                point.x + HALF_BODY, point.y + SretenieEntity.HEIGHT, point.z + HALF_BODY);
    }

    static Vec3 site(ServerLevel level, InkLandsLayout layout, Vec3 position, boolean unoccupied) {
        BlockPos column = BlockPos.containing(position);
        var chunk = LoadedFaunaTerrain.chunk(level, column);
        if (chunk == null) return null;
        int y = LoadedFaunaTerrain.surface(chunk, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
        BlockPos feet = column.atY(y);
        Vec3 at = Vec3.atBottomCenterOf(feet);
        AABB body = box(at);
        var floor = chunk.getBlockState(feet.below());
        if (!validRegion(level, layout, at) || floor.is(BlockTags.LOGS) || floor.is(BlockTags.LEAVES)
                || !floor.getFluidState().isEmpty() || !floor.isFaceSturdy(level, feet.below(), Direction.UP)
                || !LoadedFaunaTerrain.free(level, null, body) || level.containsAnyLiquid(body)
                || unoccupied && !level.noCollision(body)) return null;
        return at;
    }

    static boolean activePlayer(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator();
    }

    static double horizontalSq(Vec3 one, Vec3 other) {
        return Mth.square(one.x - other.x) + Mth.square(one.z - other.z);
    }

    static boolean within(ServerPlayer player, Vec3 point, double range) {
        return activePlayer(player) && horizontalSq(player.position(), point) < range * range;
    }

    static boolean visible(ServerLevel level, ServerPlayer player, Vec3 feet) {
        var eyes = player.getEyePosition();
        Vec3 center = feet.add(0, 2.45, 0);
        Vec3 ray = center.subtract(eyes);
        if (player.getLookAngle().dot(ray.normalize()) < .37) return false;
        AABB span = new AABB(eyes, center);
        // Missing chunks are conservative: don't reveal a body through unknown
        // terrain or force a synchronous clip query across the load boundary.
        return !LoadedFaunaTerrain.loaded(level, span, 0) || level.clip(new ClipContext(eyes, center,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    static float yaw(InkLandsLayout layout, int road, double along, int sign) {
        var tangent = layout.roadDirection(road, along);
        return (float) Math.toDegrees(Math.atan2(-sign * tangent[0], sign * tangent[1]));
    }
}
