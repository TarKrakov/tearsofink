package com.tarkrakov.tearsofink.entity.berengar;

import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BerengarPoseTest {
    public static void main(String[] args) {
        require(BerengarExport.CLIPS.size() == 16, "clip count");
        for (var clip : BerengarExport.CLIPS.values()) {
            for (var track : clip.tracks()) {
                float last = -1;
                for (float[] key : track.keys()) {
                    require(key[0] >= last && key[0] <= clip.duration(), "keys within clip, ordered");
                    last = key[0];
                }
            }
        }
        require(BerengarPose.duration("death") == 7.5f, "death length");
        require(BerengarPose.sample("idle", 2.25f).part("head")
                .equals(BerengarPose.sample("idle", .25f).part("head")), "idle loops");
        for (String sword : new String[]{"r_sword", "l_sword"}) {
            require(position(BerengarPose.sample("death", 7.5f).transform(sword))
                    .equals(position(BerengarPose.sample("death", 9).transform(sword))), "death holds");
            require(position(BerengarPose.series(2.75f).transform(sword))
                    .equals(position(BerengarPose.sample("slash_double", 1.25f).transform(sword))), "series end");
            for (float splice : new float[]{.75f, 1.50f, 1.25f, 2.00f}) {
                Vector3f before = position(BerengarPose.series(splice - .0001f).transform(sword));
                Vector3f after = position(BerengarPose.series(splice + .0001f).transform(sword));
                require(before.distance(after) < .25f, "continuous sword pose at " + splice);
            }
        }
        require(BerengarPose.series(.95f).part("hand_r")
                .equals(BerengarPose.sample("slash_right", .95f).part("hand_r")), "right hand follows recovery");
        require(BerengarPose.series(.95f).part("hand_l")
                .equals(BerengarPose.sample("slash_left", .95f - .75f).part("hand_l")), "left hand starts during recovery");
    }

    private static Vector3f position(Matrix4f transform) {
        return transform.transformPosition(0, 0, -60, new Vector3f());
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
