package com.tarkrakov.tearsofink.entity.azatoth;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Continuous client playhead with a bounded correction to each server snapshot. */
public final class AzatothPlayback {
    public record Frame(CompoundTag state, CompoundTag previous, float from, float to,
                        float baseFrom, float baseTo, float walkFrom, float walkTo,
                        float hoverFrom, float hoverTo, AzatothPose handoff, float handoffAge) {
        public String clip() { return state.getString("clip"); }
        public float time(float partial) { return Mth.lerp(partial, from, to); }
        public float clock(float partial) { return state.getInt("clock") - 1 + partial; }
        public float visibility(float partial) {
            return 1 - Mth.lerp(partial, previous.getFloat("fade"), state.getFloat("fade"));
        }

        public AzatothPose pose(float partial) {
            AzatothPose next = AzatothPose.compose(Mth.lerp(partial, baseFrom, baseTo),
                    Mth.lerp(partial, walkFrom, walkTo), Mth.lerp(partial, hoverFrom, hoverTo),
                    clip(), time(partial));
            if (handoff == null) return next;
            return handoff.blend(next, AzatothPose.smooth((handoffAge + partial) / 3.5f));
        }

        public Vec3 blendPoint(String key, float partial) {
            Vec3 at = read(state, key);
            return previous.contains(key) ? read(previous, key).lerp(at, partial) : at;
        }
    }

    private Frame frame = new Frame(new CompoundTag(), new CompoundTag(), 0, 0, 0, 0, 0, 0, 0, 0, null, 0);
    private int sequence = -1;

    Frame frame() { return frame; }

    void advance(CompoundTag state) {
        float rate = state.contains("rate") ? state.getFloat("rate") : 1;
        float reported = state.getInt("tick") * rate / 20f;
        float latestBase = state.getFloat("base");
        float base = frame.baseTo;
        float from = frame.to;
        float to;
        AzatothPose handoff = frame.handoff;
        float age = frame.handoffAge + 1;
        if (state.getInt("sequence") != sequence) {
            handoff = sequence < 0 ? null : frame.pose(1);
            age = 0;
            from = reported;
            to = reported;
        } else {
            to = state.getString("clip").isEmpty() ? reported : advanceClock(from, reported, rate);
        }
        if (sequence < 0) base = latestBase;
        sequence = state.getInt("sequence");
        frame = new Frame(state, frame.state, from, to, base, advanceClock(base, latestBase, 1),
                frame.walkTo, state.getFloat("walk"), frame.hoverTo, state.getFloat("hover"),
                age > 4 ? null : handoff, age);
    }

    private static float advanceClock(float time, float reported, float rate) {
        float step = .05f * rate;
        float predicted = time + step;
        float correction = Mth.clamp((reported - predicted) * .22f, -.7f * step, .5f * step);
        return Math.max(time, Math.min(predicted + correction, reported + step));
    }

    public static void write(CompoundTag outer, String key, Vec3 point) {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("x", point.x);
        tag.putDouble("y", point.y);
        tag.putDouble("z", point.z);
        outer.put(key, tag);
    }

    public static Vec3 read(CompoundTag outer, String key) {
        CompoundTag tag = outer.getCompound(key);
        return new Vec3(tag.getDouble("x"), tag.getDouble("y"), tag.getDouble("z"));
    }
}
