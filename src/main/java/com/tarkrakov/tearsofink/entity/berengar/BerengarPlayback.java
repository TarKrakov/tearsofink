package com.tarkrakov.tearsofink.entity.berengar;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

/** Client-tick snapshot. Rendering does not read a newer packet over an older playhead. */
final class BerengarPlayback {
    record Frame(String clip, String previousClip, float previousTime, float from, float to,
                 boolean phaseTwo, CompoundTag effects, BerengarPose handoff) {
        float time(float partial) {
            return Mth.lerp(partial, from, to);
        }

        BerengarPose pose(float partial) {
            BerengarPose next = BerengarPose.transition(clip, time(partial), previousClip, previousTime);
            return handoff == null ? next : handoff.blend(next, partial);
        }
    }

    private long sequence = -1;
    private Frame frame = new Frame("idle", "idle", 0, 0, 0, false, new CompoundTag(), null);

    Frame frame() {
        return frame;
    }

    void advance(CompoundTag state, CompoundTag effects) {
        if (state.isEmpty()) {
            float last = frame.to;
            frame = new Frame("idle", "idle", 0, last, last + .05f, false, effects, null);
            return;
        }

        String clip = state.getString("clip");
        float serverTime = state.getFloat("time");
        long serial = state.getLong("sequence");
        float from = frame.to;
        float to;
        BerengarPose handoff = null;
        if (serial != sequence) {
            // Bridge a clip boundary from the actual displayed pose, including an interrupted blend.
            // A late join already has a valid server pose for its first frame.
            if (sequence >= 0) handoff = frame.pose(1);
            from = to = serverTime;
            sequence = serial;
        } else {
            float step = state.contains("rate") ? state.getFloat("rate") / 20 : .05f;
            float correction = (serverTime - from) * .18f;
            to = Math.max(from, Math.min(from + Mth.clamp(step + correction, .015f, step + .04f),
                    serverTime + 2 * step));
        }
        frame = new Frame(clip, state.getString("previous"), state.getFloat("previousTime"),
                from, to, state.getBoolean("phaseTwo"), effects, handoff);
    }
}
