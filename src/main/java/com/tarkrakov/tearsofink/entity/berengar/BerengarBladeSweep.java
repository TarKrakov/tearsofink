package com.tarkrakov.tearsofink.entity.berengar;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Separating-axis test between a transformed author cuboid and a player box. */
final class BerengarBladeSweep {
    private static final Vec3[] WORLD_AXES = {new Vec3(1, 0, 0), new Vec3(0, 1, 0), new Vec3(0, 0, 1)};

    private BerengarBladeSweep() {}

    static Vec3 point(Matrix4f matrix, float x, float y, float z) {
        Vector3f p = matrix.transformPosition(x, y, z, new Vector3f());
        return new Vec3(p.x, p.y, p.z);
    }

    static Matrix4f frame(Vec3 origin, float yaw) {
        float s = BerengarTuning.SCALE / 16;
        return new Matrix4f().translation((float)origin.x, (float)origin.y, (float)origin.z)
                .rotateY((float)Math.toRadians(180 - yaw)).scale(-s, -s, s).translate(0, -24, 0);
    }

    static Vec3 contact(Matrix4f matrix, float[] box, AABB player) {
        Vec3 center = point(matrix, box[0] + box[3] / 2, box[1] + box[4] / 2, box[2] + box[5] / 2);
        Vec3 delta = player.getCenter().subtract(center);
        // Reject distant targets before constructing the local axes.
        if (delta.lengthSqr() > 16) return null;
        Vec3[] halfAxes = {
                direction(matrix, box[3] / 2, 0, 0),
                direction(matrix, 0, box[4] / 2, 0),
                direction(matrix, 0, 0, box[5] / 2)
        };
        Vec3 half = new Vec3(player.getXsize() / 2, player.getYsize() / 2, player.getZsize() / 2);
        for (Vec3 axis : WORLD_AXES) if (separated(axis, delta, half, halfAxes)) return null;
        for (Vec3 bladeAxis : halfAxes) {
            if (separated(bladeAxis, delta, half, halfAxes)) return null;
            for (Vec3 axis : WORLD_AXES)
                if (separated(axis.cross(bladeAxis), delta, half, halfAxes)) return null;
        }
        Vec3 nearest = center;
        for (Vec3 axis : halfAxes) {
            double lengthSquared = axis.lengthSqr();
            if (lengthSquared > 1e-8) nearest = nearest.add(axis.scale(Math.clamp(delta.dot(axis) / lengthSquared, -1, 1)));
        }
        return nearest;
    }

    private static boolean separated(Vec3 axis, Vec3 delta, Vec3 half, Vec3[] bladeAxes) {
        double extent = Math.abs(axis.x) * half.x + Math.abs(axis.y) * half.y + Math.abs(axis.z) * half.z;
        for (Vec3 bladeAxis : bladeAxes) extent += Math.abs(axis.dot(bladeAxis));
        return Math.abs(delta.dot(axis)) > extent + 1e-6;
    }

    private static Vec3 direction(Matrix4f matrix, float x, float y, float z) {
        Vector3f p = matrix.transformDirection(x, y, z, new Vector3f());
        return new Vec3(p.x, p.y, p.z);
    }
}
