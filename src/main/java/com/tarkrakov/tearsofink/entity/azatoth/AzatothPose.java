package com.tarkrakov.tearsofink.entity.azatoth;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Shared Blockbench pose sampler. All values are in model units until worldPoint. */
public final class AzatothPose {
    public static final float SCALE = .98f;
    public static final float GROUND_OFFSET = 1.52f;
    private static final float BLEND = .18f;
    private static final Map<String, Bone> BONES = new LinkedHashMap<>();
    private static final Map<String, Clip> CLIPS = new LinkedHashMap<>();

    private record Bone(String parent, float[] bind) {}
    private record Clip(float length, boolean loop, Track[] tracks) {}
    private record Track(String bone, int channel, Key[] keys) {}
    private record Key(float time, int mode, float[] pre, float[] post,
                       float[] leftTime, float[] leftValue, float[] rightTime, float[] rightValue) {}

    static {
        var stream = AzatothPose.class.getResourceAsStream("/assets/tears-of-ink/azatoth/rig.json");
        var data = JsonParser.parseReader(new InputStreamReader(Objects.requireNonNull(stream),
                StandardCharsets.UTF_8)).getAsJsonObject();
        data.getAsJsonObject("bones").entrySet().forEach(entry -> {
            var value = entry.getValue().getAsJsonArray();
            float[] bind = new float[9];
            System.arraycopy(vector(value.get(1).getAsJsonArray()), 0, bind, 0, 6);
            bind[6] = bind[7] = bind[8] = 1;
            BONES.put(entry.getKey(), new Bone(value.get(0).getAsString(), bind));
        });
        data.getAsJsonObject("clips").entrySet().forEach(entry -> {
            var value = entry.getValue().getAsJsonArray();
            var channels = value.get(2).getAsJsonArray();
            Track[] tracks = new Track[channels.size()];
            for (int i = 0; i < tracks.length; i++) {
                var channel = channels.get(i).getAsJsonArray();
                var keys = channel.get(2).getAsJsonArray();
                Key[] frames = new Key[keys.size()];
                for (int k = 0; k < frames.length; k++) {
                    var key = keys.get(k).getAsJsonArray();
                    var points = key.get(2).getAsJsonArray();
                    float[] zero = {0, 0, 0};
                    float[] pre = vector(points.get(0).getAsJsonArray());
                    float[] post = points.size() == 1 ? pre : vector(points.get(1).getAsJsonArray());
                    frames[k] = new Key(key.get(0).getAsFloat(), key.get(1).getAsInt(), pre, post,
                            key.size() > 3 ? vector(key.get(3).getAsJsonArray()) : zero,
                            key.size() > 3 ? vector(key.get(4).getAsJsonArray()) : zero,
                            key.size() > 3 ? vector(key.get(5).getAsJsonArray()) : zero,
                            key.size() > 3 ? vector(key.get(6).getAsJsonArray()) : zero);
                }
                tracks[i] = new Track(channel.get(0).getAsString(), channel.get(1).getAsInt(), frames);
            }
            CLIPS.put(entry.getKey(), new Clip(value.get(0).getAsFloat(), value.get(1).getAsBoolean(), tracks));
        });
    }

    private final Map<String, float[]> parts = new LinkedHashMap<>();

    private AzatothPose() {
        BONES.forEach((name, bone) -> parts.put(name, bone.bind.clone()));
    }

    public static Iterable<String> bones() { return BONES.keySet(); }
    public static String parent(String bone) { return BONES.get(bone).parent; }
    public static float length(String clip) { return CLIPS.get(clip).length; }
    public float component(String bone, int component) { return parts.get(bone)[component]; }

    /** Base clocks continue under the cast. Only authored tracks replace their base channels. */
    public static AzatothPose compose(float baseTime, float walk, float hover, String action, float time) {
        AzatothPose pose = new AzatothPose();
        pose.apply("idle", baseTime, 1, true);
        pose.apply("walk", baseTime, walk * (1 - hover), true);
        pose.apply("hover", baseTime, hover, true);
        if (!action.isEmpty()) {
            float end = length(action);
            boolean linked = action.equals("beam_start") || action.equals("beam_loop") || action.equals("ascension") || action.equals("applause");
            float in = action.equals("beam_loop") || action.equals("beam_end") || action.equals("landing") ? 1 : smooth(time / BLEND);
            float out = linked ? 1 : smooth((end - time) / BLEND);
            pose.apply(action, time, in * out, action.equals("beam_loop"));
        }
        return pose;
    }

    public static AzatothPose authored(String clip, float time) {
        AzatothPose pose = new AzatothPose();
        pose.apply(clip, time, 1, false);
        return pose;
    }

    AzatothPose blend(AzatothPose next, float amount) {
        if (amount >= 1) return next;
        AzatothPose result = new AzatothPose();
        result.parts.forEach((name, values) -> {
            for (int i = 0; i < values.length; i++)
                values[i] = Mth.lerp(amount, component(name, i), next.component(name, i));
        });
        return result;
    }

    private void apply(String name, float time, float weight, boolean repeat) {
        if (weight <= 0) return;
        Clip clip = CLIPS.get(name);
        time = Mth.clamp(time, 0, repeat && clip.loop ? Float.MAX_VALUE : clip.length);
        if (repeat && clip.loop) time %= clip.length;
        for (Track track : clip.tracks) {
            float[] bind = BONES.get(track.bone).bind;
            float[] p = parts.get(track.bone);
            int start = track.channel * 3;
            for (int axis = 0; axis < 3; axis++) {
                float value = sample(track.keys, time, axis, clip.loop);
                // The authored Java export flips X/Y for both offsets and Euler deltas.
                if (track.channel < 2 && axis < 2) value = -value;
                if (track.channel == 1) value *= Mth.DEG_TO_RAD;
                int index = start + axis;
                float target = track.channel == 2 ? value : bind[index] + value;
                p[index] = Mth.lerp(weight, p[index], target);
            }
        }
    }

    private static float sample(Key[] keys, float time, int axis, boolean loop) {
        if (time < keys[0].time) return keys[0].pre[axis];
        int i = 0;
        while (i + 1 < keys.length && time >= keys[i + 1].time) i++;
        Key a = keys[i];
        if (time == a.time) return a.pre[axis];
        if (i + 1 == keys.length || a.mode == 3) return a.post[axis];
        Key b = keys[i + 1];
        float duration = b.time - a.time;
        float t = (time - a.time) / duration;
        float y0 = a.post[axis], y3 = b.pre[axis];
        // Blockbench gives Catmull–Rom priority on a mixed Catmull–Rom/Bézier interval.
        if (a.mode == 1 || b.mode == 1) {
            boolean wrap = loop && keys.length >= 3;
            Key prior = i > 0 ? keys[i - 1] : wrap ? keys[keys.length - 2] : null;
            Key following = i + 2 < keys.length ? keys[i + 2] : wrap ? keys[1] : null;
            float p = prior != null && a.pre == a.post ? prior.post[axis] : y0;
            float q = following != null && b.pre == b.post ? following.pre[axis] : y3;
            return .5f * (2 * y0 + t * (y3 - p + t * (2 * p - 5 * y0 + 4 * y3 - q
                    + t * (3 * y0 - p - 3 * y3 + q))));
        }
        if (a.mode == 2 || b.mode == 2) {
            float x1 = Mth.clamp(a.rightTime[axis] / duration, 0, 1);
            float x2 = 1 + Mth.clamp(b.leftTime[axis] / duration, -1, 0);
            float low = 0, high = 1;
            for (int n = 0; n < 16; n++) {
                float mid = (low + high) / 2;
                if (cubic(mid, 0, x1, x2, 1) < t) low = mid;
                else high = mid;
            }
            return cubic((low + high) / 2, y0, y0 + a.rightValue[axis], y3 + b.leftValue[axis], y3);
        }
        return Mth.lerp(t, y0, y3);
    }

    private static float cubic(float t, float a, float b, float c, float d) {
        float s = 1 - t;
        return s * s * s * a + 3 * s * s * t * b + 3 * s * t * t * c + t * t * t * d;
    }

    private Matrix4f transform(String bone) {
        String parent = parent(bone);
        Matrix4f matrix = parent.isEmpty() ? new Matrix4f() : transform(parent);
        float[] p = parts.get(bone);
        return matrix.translate(p[0], p[1], p[2]).rotateZYX(p[5], p[4], p[3]).scale(p[6], p[7], p[8]);
    }

    public Vec3 worldPoint(String bone, float x, float y, float z, Vec3 origin, float yaw) {
        Vector3f p = transform(bone).transformPosition(x, y, z, new Vector3f());
        return origin.add(new Vec3(-p.x / 16, GROUND_OFFSET - p.y / 16, p.z / 16)
                .scale(SCALE).yRot((180 - yaw) * Mth.DEG_TO_RAD));
    }

    public Vec3 hand(Vec3 origin, float yaw) { return worldPoint("hand_r_3", 0, 4, -1, origin, yaw); }
    public Vec3 staff(Vec3 origin, float yaw) { return worldPoint("staff", -83.5f, 0, 0, origin, yaw); }

    public Vec3 palmAverage(Vec3 origin, float yaw) {
        return palm(false, origin, yaw).lerp(palm(true, origin, yaw), .5);
    }

    Vec3 palm(boolean left, Vec3 origin, float yaw) {
        return worldPoint(left ? "hand_l_3" : "hand_r_3", 0, 3, -1, origin, yaw);
    }

    public record Staff(Vec3 pivot, Quaternionf rotation) {
        public Staff blend(Staff target, float t) {
            return new Staff(pivot.lerp(target.pivot, t), new Quaternionf(rotation).slerp(target.rotation, t));
        }

        void write(CompoundTag parent) {
            CompoundTag tag = new CompoundTag();
            AzatothPlayback.write(tag, "pivot", pivot);
            tag.putFloat("x", rotation.x);
            tag.putFloat("y", rotation.y);
            tag.putFloat("z", rotation.z);
            tag.putFloat("w", rotation.w);
            parent.put("staff", tag);
        }

        public static Staff read(CompoundTag parent) {
            var tag = parent.getCompound("staff");
            return new Staff(AzatothPlayback.read(tag, "pivot"),
                    new Quaternionf(tag.getFloat("x"), tag.getFloat("y"), tag.getFloat("z"), tag.getFloat("w")));
        }
    }

    public Staff staffFrame(Vec3 origin, float yaw) {
        Matrix4f rotation = new Matrix4f().rotateY((180 - yaw) * Mth.DEG_TO_RAD).rotateZ(Mth.PI)
                .mul(transform("staff"));
        return new Staff(worldPoint("staff", 0, 0, 0, origin, yaw),
                rotation.getNormalizedRotation(new Quaternionf()));
    }

    static float smooth(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float[] vector(JsonArray values) {
        float[] out = new float[values.size()];
        for (int i = 0; i < out.length; i++) out[i] = values.get(i).getAsFloat();
        return out;
    }
}
