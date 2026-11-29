package com.tarkrakov.tearsofink.client.entity;

import com.google.gson.Gson;
import com.tarkrakov.tearsofink.entity.ThirstyEntity.Clip;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/** Bakes the authored tracks to their ModelParts and evaluates Blockbench curves in model space. */
final class ThirstyAnimation {
    private record Key(float time, float[] value, String kind,
                       float[] leftTime, float[] rightTime, float[] leftValue, float[] rightValue) {
        boolean catmull() { return kind.equals("catmullrom"); }
        boolean bezier() { return kind.equals("bezier"); }
    }
    private record Track(String bone, boolean rotation, Key[] keys) {}
    private record Source(String name, float length, boolean loop, Track[] tracks) {}
    private record Channel(ModelPart part, Track track) {}
    private record Baked(Source source, Channel[] channels) {}

    private static final Source[] SOURCES = load();
    private final Map<Clip, Baked> clips = new EnumMap<>(Clip.class);

    private static Source[] load() {
        var assets = Objects.requireNonNull(ThirstyAnimation.class.getResourceAsStream("/assets/tears-of-ink/thirsty_animations.json"),
                "Missing generated Thirsty animation data");
        try (var reader = new InputStreamReader(assets, StandardCharsets.UTF_8)) {
            return new Gson().fromJson(reader, Source[].class);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Could not read Thirsty animation data", e);
        }
    }

    ThirstyAnimation(ThirstyModel model) {
        for (Source source : SOURCES) {
            Clip clip = Clip.valueOf(source.name.toUpperCase(Locale.ROOT));
            if (Math.abs(source.length - clip.seconds) > .00001 || source.loop != (clip.ticks == 0)) {
                throw new IllegalStateException("Thirsty animation timings changed: " + source.name);
            }
            Channel[] channels = new Channel[source.tracks.length];
            for (int i = 0; i < channels.length; i++) {
                Track track = source.tracks[i];
                channels[i] = new Channel(model.getAnyDescendantWithName(track.bone).orElseThrow(), track);
            }
            clips.put(clip, new Baked(source, channels));
        }
    }

    void apply(Clip clip, float elapsed) {
        Baked baked = clips.get(clip);
        float time = baked.source.loop ? elapsed % baked.source.length : Math.min(elapsed, baked.source.length);
        for (Channel channel : baked.channels) apply(channel, baked.source.loop, time);
    }

    private static void apply(Channel channel, boolean loop, float time) {
        Track track = channel.track;
        Key[] keys = track.keys;
        int right = 0;
        while (right < keys.length && keys[right].time < time) right++;
        int last = keys.length - 1;
        int from = Math.max(0, right - 1), to = Math.min(right, last);
        if (right > last) from = last;
        ModelPart part = channel.part;
        float x = sample(keys, from, to, 0, time, loop);
        float y = sample(keys, from, to, 1, time, loop);
        float z = sample(keys, from, to, 2, time, loop);
        if (track.rotation) {
            part.xRot -= x * Mth.DEG_TO_RAD;
            part.yRot -= y * Mth.DEG_TO_RAD;
            part.zRot += z * Mth.DEG_TO_RAD;
        } else {
            part.x -= x;
            part.y -= y;
            part.z += z;
        }
    }

    private static float sample(Key[] keys, int from, int to, int axis, float time, boolean loop) {
        Key a = keys[from], b = keys[to];
        float first = a.value[axis], last = b.value[axis];
        if (from == to) return first;
        float duration = b.time - a.time;
        float t = Mth.clamp((time - a.time) / duration, 0, 1);
        if (t == 0) return first;
        if (t == 1) return last;
        if (a.catmull() || b.catmull()) {
            boolean wrap = loop && keys.length >= 3;
            float before = from > 0 ? keys[from - 1].value[axis] : wrap ? keys[keys.length - 2].value[axis] : 2 * first - last;
            float after = to + 1 < keys.length ? keys[to + 1].value[axis] : wrap ? keys[1].value[axis] : 2 * last - first;
            return Mth.catmullrom(t, before, first, last, after);
        }
        if (!a.bezier() && !b.bezier()) return Mth.lerp(t, first, last);
        float x1 = a.bezier() ? Mth.clamp(a.rightTime[axis] / duration, 0, 1) : 0;
        float x2 = b.bezier() ? 1 + Mth.clamp(b.leftTime[axis] / duration, -1, 0) : 1;
        float y1 = a.bezier() ? first + a.rightValue[axis] : first;
        float y2 = b.bezier() ? last + b.leftValue[axis] : last;
        // Handle times are per axis. Invert the time curve before evaluating its value curve.
        float low = 0, high = 1;
        for (int i = 0; i < 14; i++) {
            float mid = (low + high) * .5f;
            if (cubic(mid, 0, x1, x2, 1) < t) low = mid;
            else high = mid;
        }
        return cubic((low + high) * .5f, first, y1, y2, last);
    }

    private static float cubic(float t, float a, float b, float c, float d) {
        float u = 1 - t;
        return u * u * u * a + 3 * u * u * t * b + 3 * u * t * t * c + t * t * t * d;
    }
}
