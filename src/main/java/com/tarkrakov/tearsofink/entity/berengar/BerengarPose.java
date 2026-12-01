package com.tarkrakov.tearsofink.entity.berengar;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** Samples the exported bind rig and animation channels in model units. */
public final class BerengarPose {
    private static final String[] SLASHES = {"slash_right", "slash_left", "slash_double"};
    private static final float SLASH_SPACING = .75f;
    public static final float SERIES_LENGTH = 2.75f;

    public record Part(float x, float y, float z, float pitch, float yaw, float roll,
                       float scaleX, float scaleY, float scaleZ) {
        Part blend(Part next, float weight) {
            if (weight == 0) return this;
            if (weight == 1) return next;
            return new Part(mix(x, next.x, weight), mix(y, next.y, weight), mix(z, next.z, weight),
                    mix(pitch, next.pitch, weight), mix(yaw, next.yaw, weight), mix(roll, next.roll, weight),
                    mix(scaleX, next.scaleX, weight), mix(scaleY, next.scaleY, weight), mix(scaleZ, next.scaleZ, weight));
        }
    }

    private final Map<String, Part> parts;

    private BerengarPose(Map<String, Part> parts) {
        this.parts = parts;
    }

    public Part part(String bone) {
        Part part = parts.get(bone);
        if (part != null) return part;
        BerengarExport.Bone bind = BerengarExport.BONES.get(bone);
        return new Part(bind.x(), bind.y(), bind.z(), bind.pitch(), bind.yaw(), bind.roll(), 1, 1, 1);
    }

    public static float duration(String clip) {
        return BerengarExport.CLIPS.get(clip).duration();
    }

    public static BerengarPose sample(String name, float seconds) {
        BerengarExport.Clip clip = BerengarExport.CLIPS.get(name);
        float time = Math.max(0, seconds);
        time = clip.loop() ? time % clip.duration() : Math.min(time, clip.duration());
        Map<String, Part> parts = new HashMap<>();
        BerengarPose pose = new BerengarPose(parts);
        for (BerengarExport.Track track : clip.tracks()) {
            float x = sample(track.keys(), time, 1);
            float y = sample(track.keys(), time, 2);
            float z = sample(track.keys(), time, 3);
            Part old = pose.part(track.bone());
            Part next = switch (track.channel()) {
                case 0 -> new Part(old.x + x, old.y - y, old.z + z, old.pitch, old.yaw, old.roll,
                        old.scaleX, old.scaleY, old.scaleZ);
                case 1 -> new Part(old.x, old.y, old.z,
                        old.pitch + radians(x), old.yaw + radians(y), old.roll + radians(z),
                        old.scaleX, old.scaleY, old.scaleZ);
                case 2 -> new Part(old.x, old.y, old.z, old.pitch, old.yaw, old.roll, x, y, z);
                default -> throw new IllegalStateException("Unknown animation channel");
            };
            parts.put(track.bone(), next);
        }
        return pose;
    }

    public static BerengarPose series(float seconds) {
        int strike = Math.min(2, Math.max(0, (int) (seconds / SLASH_SPACING)));
        float time = seconds - strike * SLASH_SPACING;
        BerengarPose next = sample(SLASHES[strike], time);
        if (strike == 0) return next;
        BerengarPose previous = sample(SLASHES[strike - 1], time + SLASH_SPACING);
        Map<String, Part> parts = new HashMap<>();
        for (String bone : BerengarExport.BONES.keySet()) {
            float weight = smooth(time / .50f);
            if (strike == 1) {
                if (bone.startsWith("hand_l") || bone.equals("l_sword")) weight = smooth(time / .15f);
                if (bone.startsWith("hand_r") || bone.equals("r_sword")) weight = smooth((time - .30f) / .20f);
            }
            parts.put(bone, previous.part(bone).blend(next.part(bone), weight));
        }
        return new BerengarPose(parts);
    }

    private static BerengarPose rawPose(String clip, float time) {
        if (clip.equals("series")) return series(time);
        BerengarPose pose = sample(clip, time);
        float flight = switch (clip) {
            case "leap_start" -> Mth.clamp((time - 1) / .15f, 0, 1);
            case "leap_loop" -> 1;
            case "leap_land" -> 1 - Mth.clamp(time / BerengarTuning.LEAP_IMPACT, 0, 1);
            default -> 0;
        };
        return pose.offsetRootY(10 * flight);
    }

    static BerengarPose transition(String clip, float time, String before, float from) {
        BerengarPose next = rawPose(clip, time);
        if (clip.equals("hook_miss") && before.equals("hook") && time < BerengarTuning.HOOK_MISS_REJOIN + .13f)
            return rawPose(before, from).blend(next, (time - BerengarTuning.HOOK_MISS_REJOIN) / .13f);
        if (time >= .18f || clip.equals("leap_loop") || clip.equals("death")) return next;
        return rawPose(before, from).blend(next, time / .18f);
    }

    public BerengarPose blend(BerengarPose next, float weight) {
        Map<String, Part> blended = new HashMap<>();
        float eased = smooth(weight);
        for (String bone : BerengarExport.BONES.keySet())
            blended.put(bone, part(bone).blend(next.part(bone), eased));
        return new BerengarPose(blended);
    }

    public BerengarPose offsetRootY(float amount) {
        if (amount == 0) return this;
        Map<String, Part> shifted = new HashMap<>(parts);
        Part root = part("main");
        shifted.put("main", new Part(root.x, root.y + amount, root.z, root.pitch, root.yaw, root.roll,
                root.scaleX, root.scaleY, root.scaleZ));
        return new BerengarPose(shifted);
    }

    /** Local bone space to model space, with ModelPart's Z-Y-X rotation order. */
    public Matrix4f transform(String bone) {
        BerengarExport.Bone bind = BerengarExport.BONES.get(bone);
        Matrix4f matrix = bone.equals("main") ? new Matrix4f() : transform(bind.parent());
        Part p = part(bone);
        return matrix.translate(p.x, p.y, p.z).rotateZYX(p.roll, p.yaw, p.pitch).scale(p.scaleX, p.scaleY, p.scaleZ);
    }

    private static float sample(float[][] keys, float time, int axis) {
        if (time <= keys[0][0]) return keys[0][axis];
        int end = 1;
        while (end < keys.length && time > keys[end][0]) end++;
        if (end == keys.length) return keys[end - 1][axis];

        float[] from = keys[end - 1];
        float[] to = keys[end];
        float weight = (time - from[0]) / (to[0] - from[0]);
        float b = from[axis];
        float c = to[axis];
        if (to[4] == 0) return mix(b, c, weight);
        float a = keys[Math.max(0, end - 2)][axis];
        float d = keys[Math.min(keys.length - 1, end + 1)][axis];
        return .5f * (2 * b + weight * (c - a
                + weight * (2 * a - 5 * b + 4 * c - d + weight * (3 * b - a - 3 * c + d))));
    }

    private static float smooth(float value) {
        float t = Math.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float radians(float value) {
        return value * ((float) Math.PI / 180);
    }

    private static float mix(float from, float to, float weight) {
        return from + (to - from) * weight;
    }
}
