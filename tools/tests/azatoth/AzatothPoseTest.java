package com.tarkrakov.tearsofink.entity.azatoth;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class AzatothPoseTest {
    private static final float EPSILON = .0002f;

    public static void main(String[] args) throws Exception {
        allAuthoredKeys();
        castsPreserveBase();
        synchronizedHandoff();
        finale();
        encounterGeometry();
        System.out.println("Azatoth pose, events, finale and combat geometry passed");
    }

    private static void allAuthoredKeys() throws Exception {
        var stream = AzatothPose.class.getResourceAsStream("/assets/tears-of-ink/azatoth/rig.json");
        var data = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
        int count = 0;
        for (var entry : data.getAsJsonObject("clips").entrySet()) {
            String name = entry.getKey();
            var value = entry.getValue().getAsJsonArray();
            float end = value.get(0).getAsFloat();
            close(AzatothPose.length(name), end, name + " duration");
            for (var node : value.get(2).getAsJsonArray()) {
                var track = node.getAsJsonArray();
                String bone = track.get(0).getAsString();
                int channel = track.get(1).getAsInt();
                var bind = data.getAsJsonObject("bones").getAsJsonArray(bone).get(1).getAsJsonArray();
                for (var row : track.get(2).getAsJsonArray()) {
                    var key = row.getAsJsonArray();
                    float time = key.get(0).getAsFloat();
                    var points = key.get(2).getAsJsonArray();
                    var target = points.get(0).getAsJsonArray();
                    var actual = AzatothPose.authored(name, time);
                    for (int axis = 0; axis < 3; axis++) {
                        int component = channel * 3 + axis;
                        float raw = target.get(axis).getAsFloat();
                        if (channel < 2 && axis < 2) raw *= -1;
                        if (channel == 1) raw *= Mth.DEG_TO_RAD;
                        float expected = channel == 2 ? raw : bind.get(component).getAsFloat() + raw;
                        close(actual.component(bone, component), expected, name + "/" + bone + "/" + time);
                    }
                    count++;
                }
            }
        }
        check(count == 1722, "All 1722 authored keys");
        check(AzatothPose.parent("hand_l_finger_").equals("hand_r_3"), "Finger UUID hierarchy");
        float a = AzatothPose.authored("teleport", 0).component("hand_r", 3);
        float b = AzatothPose.authored("teleport", .5f).component("hand_r", 3);
        float early = AzatothPose.authored("teleport", .125f).component("hand_r", 3);
        check(early < a && early > b && Math.abs(early - Mth.lerp(.25f, a, b)) > .01f, "Bezier time handles preserved");
    }

    private static void castsPreserveBase() {
        for (float hover : new float[]{0, 1}) {
            float baseClock = 7.64f;
            var base = AzatothPose.compose(baseClock, 1, hover, "", 0);
            var active = AzatothPose.compose(baseClock, 1, hover, "cast_projectile", .85f);
            var ended = AzatothPose.compose(baseClock, 1, hover, "cast_projectile", 4);
            for (String bone : new String[]{"staff", "hand_l_3", "head_with_neck", "leg_l_2"}) {
                for (int c = 0; c < 9; c++) {
                    close(base.component(bone, c), active.component(bone, c), "Unkeyed base channel");
                    close(base.component(bone, c), ended.component(bone, c), "Return to current base phase");
                }
            }
            check(active.hand(Vec3.ZERO, 0).distanceTo(base.hand(Vec3.ZERO, 0)) > .25, "Cast changes the correct hand");
        }
        var highBeam = AzatothPose.compose(1, 0, 1, "beam_loop", .4f);
        var below = highBeam.staff(Vec3.ZERO, 80);
        var above = highBeam.staff(new Vec3(0, 5.55, 0), 80);
        close((float) (above.y - below.y), 5.55f, "High beam preserves world elevation");
    }

    private static void synchronizedHandoff() {
        AzatothPlayback playback = new AzatothPlayback();
        CompoundTag packet = new CompoundTag();
        packet.putInt("sequence", 17);
        packet.putInt("tick", 20);
        packet.putFloat("base", 10);
        packet.putString("clip", "cast_void");
        playback.advance(packet);
        close(playback.frame().time(0), 1, "Late join starts at authoritative playhead");
        packet = packet.copy();
        packet.putInt("tick", 21);
        playback.advance(packet);
        check(playback.frame().time(1) > 1, "Same sequence advances");
        Vec3 before = playback.frame().pose(1).hand(Vec3.ZERO, 0);
        packet = packet.copy();
        packet.putInt("sequence", 18);
        packet.putInt("tick", 0);
        packet.putString("clip", "ascension");
        playback.advance(packet);
        close((float) before.distanceTo(playback.frame().pose(0).hand(Vec3.ZERO, 0)), 0, "New sequence bridges actual prior pose");
    }

    private static void finale() {
        int claps = 0;
        for (float mark : AzatothFinale.CLAPS) {
            double spread = palmGap(mark);
            check(spread < palmGap(mark - .2f) && spread < palmGap(mark + .2f), "Minimum at clap: " + mark);
            check(spread < .30, "Near contact at clap: " + mark);
            for (int tick = 1; tick <= 150; tick++)
                if (AzatothTuning.crossed((tick - 1) / 20f, tick / 20f, mark)) claps++;
        }
        check(claps == 3 && palmGap(6) > .40, "Three clap contacts; hands part by 6.00");
        Vec3 at = new Vec3(1.5, 82.34, 86.5);
        var authored = AzatothPose.authored("applause", AzatothFinale.RELEASE);
        var released = authored.staffFrame(at, 128);
        var tip = released.rotation().transform(new Vector3f(-83.5f * AzatothPose.SCALE / 16, 0, 0));
        check(released.pivot().add(new Vec3(tip)).distanceTo(authored.staff(at, 128)) < .001,
                "Detached staff preserves the exact world matrix");
        var grip = AzatothPose.authored("applause", AzatothFinale.CATCH).staffFrame(at, 128);
        var start = AzatothFinale.floating(released, grip, AzatothFinale.RELEASE);
        var end = AzatothFinale.floating(released, grip, AzatothFinale.CATCH);
        check(start.pivot().distanceTo(released.pivot()) < .0001 && end.pivot().distanceTo(grip.pivot()) < .0001,
                "World path matches the released and caught position");
        check(Math.abs(end.rotation().dot(grip.rotation())) > .9999, "Catch matches orientation");
    }

    private static double palmGap(float mark) {
        var pose = AzatothPose.authored("applause", mark);
        return pose.palm(true, Vec3.ZERO, 0).distanceTo(pose.palm(false, Vec3.ZERO, 0));
    }

    private static void encounterGeometry() {
        check(AzatothTuning.health(1) == 500 && AzatothTuning.health(2) == 630
                        && AzatothTuning.health(20) == 1024, "Group health");
        check(AzatothTuning.crystalHealth(1) == 30 && AzatothTuning.crystalHealth(20) == 55, "Crystal health");
        Vec3 from = new Vec3(0, 7, 0), to = new Vec3(12, 0, 0);
        var inside = AzatothCombat.nearest(from, to, new Vec3(6, 3.5, 1));
        check(inside.distanceTo(new Vec3(6, 3.5, 0)) < .0001, "3D beam nearest");
        check(AzatothCombat.nearest(from, to, new Vec3(15, -3, 0)).equals(to), "Finite beam endpoint");
        for (float mark : new float[]{.85f, .95f, 1.1f, 1.5f, 2.35f, 4, 7.5f}) {
            check(AzatothTuning.crossed(mark - .05f, mark, mark), "Inclusive end of interval");
            check(!AzatothTuning.crossed(mark, mark + .05f, mark), "No duplicate event");
        }
    }

    private static void close(float actual, float expected, String message) {
        check(Math.abs(actual - expected) < EPSILON, message + " (" + actual + " vs " + expected + ")");
    }

    private static void check(boolean value, String message) {
        if (!value) throw new AssertionError(message);
    }
}
