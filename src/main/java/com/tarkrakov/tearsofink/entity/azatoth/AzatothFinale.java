package com.tarkrakov.tearsofink.entity.azatoth;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class AzatothFinale {
    public static final float RELEASE = .85f, RETURN = 6.62f, CATCH = 7.38f;
    static final float[] CLAPS = {3.50f, 4.50f, 5.68f};

    private AzatothFinale() {}

    public static AzatothPose.Staff floating(AzatothPose.Staff released, AzatothPose.Staff grip, float time) {
        Vector3f axis = released.rotation().transform(new Vector3f(-1, 0, 0));
        Vec3 out = new Vec3(axis.x(), 0, axis.z()).normalize();
        float rise = AzatothPose.smooth((time - RELEASE) / .68f);
        float drift = Mth.sin((time - RELEASE) * 2.25f) * .075f * rise;
        Vec3 station = released.pivot().add(out.scale(1.72 * rise))
                .add(0, .86 * rise + .40 * Mth.sin(Mth.PI * rise) + drift, 0);
        Quaternionf rotation = new Quaternionf(released.rotation()).rotateY(.18f * rise);
        float rejoin = AzatothPose.smooth((time - RETURN) / (CATCH - RETURN));
        return new AzatothPose.Staff(station.lerp(grip.pivot(), rejoin), rotation.slerp(grip.rotation(), rejoin));
    }
}
