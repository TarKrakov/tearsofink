package com.tarkrakov.tearsofink.entity.azatoth;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import com.tarkrakov.tearsofink.pantheon.PantheonMode;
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
        acceleratedCastAndRitual();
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

    private static void acceleratedCastAndRitual() {
        AzatothPlayback playback = new AzatothPlayback();
        CompoundTag packet = new CompoundTag();
        packet.putInt("sequence", 1);
        packet.putString("clip", "cast_projectile");
        packet.putFloat("rate", 1.52f);
        playback.advance(packet);
        float previous = 0;
        int releases = 0;
        for (int tick = 1; tick <= 43; tick++) {
            packet = packet.copy();
            packet.putInt("tick", tick);
            playback.advance(packet);
            float time = playback.frame().time(1);
            close(time, tick * 1.52f / 20, "Faster animation uses the server rate");
            for (float mark : AzatothTuning.ORB_MARKS)
                if (AzatothTuning.crossed(previous, time, mark)) releases++;
            previous = time;
        }
        check(releases == 3, "Faster casts still release all three volleys exactly once");
        check(AzatothTuning.columns(0) == 0 && AzatothTuning.columns(1) == 1
                && AzatothTuning.columns(3) == 3 && AzatothTuning.columns(6) == 4, "Column roster cap");
        Vec3 column = new Vec3(0, AzatothTuning.SKY_HEIGHT, 0);
        Vec3 advance = AzatothTuning.columnStep(column, new Vec3(12, 82, 10));
        close((float) advance.distanceTo(column), (float) AzatothTuning.COLUMN_SPEED, "Column chases at a capped speed");
        check(advance.y == column.y, "Column top remains at circle height");
        check(AzatothTuning.columnStep(column, new Vec3(.03, 82, 0)).equals(column.add(.03, 0, 0)),
                "Column does not overshoot a nearby target");

        float openingTurn = AzatothGigaBeam.steerYaw(0, 90, 61);
        float midwayTurn = AzatothGigaBeam.steerYaw(0, 90, 72);
        float finalTurn = AzatothGigaBeam.steerYaw(0, 90, 82);
        close(openingTurn, 3, "Giga beam initially tracks at full speed");
        check(openingTurn > midwayTurn && midwayTurn > finalTurn && finalTurn > 0,
                "Giga beam progressively slows before aim lock");
        for (int tick = 83; tick < 135; tick++)
            close(AzatothGigaBeam.steerYaw(25, 115, tick), 25, "Giga beam stays locked before and during the shot");

        Vec3 corner = new Vec3(-19.5, 82.34, 107.5);
        var planted = AzatothGigaBeam.plantedStaff(corner);
        check(planted.rotation().transform(new Vector3f(-1, 0, 0)).distance(new Vector3f(0, 1, 0)) < EPSILON,
                "Detached staff stands upright");
        close((float) planted.pivot().distanceTo(new Vec3(1.5, 82.04, 86.5)), 0, "Staff anchors at the arena center");
        var grip = AzatothPose.authored("beam_end", 2.1f).staffFrame(corner, 45);
        close((float) planted.blend(grip, 1).pivot().distanceTo(grip.pivot()), 0, "Ritual catch rejoins the grip");
    }

    private static double palmGap(float mark) {
        var pose = AzatothPose.authored("applause", mark);
        return pose.palm(true, Vec3.ZERO, 0).distanceTo(pose.palm(false, Vec3.ZERO, 0));
    }

    private static void encounterGeometry() {
        for (PantheonMode mode : PantheonMode.MENU_ORDER) {
            for (int players : new int[]{1, 2, 4, 6, 32}) {
                int base = AzatothTuning.health(players);
                check(Math.abs(mode.bossHealth(base) - Math.min(1024, base * mode.healthPercent() / 100.0)) < .001,
                        "Azatoth mode health for " + players);
            }
            for (var move : AzatothCombat.Move.values()) {
                check(move.cooldown(PantheonMode.NORMAL, false, false) == move.firstCooldown
                        && move.cooldown(PantheonMode.NORMAL, true, false) == move.secondCooldown, "Ground Normal cooldowns");
                check(move.cooldown(mode, true, true) == move.cooldown(PantheonMode.NORMAL, true, true),
                        "Air availability unchanged");
            }
            check(AzatothCombat.Move.TELEPORT_CLOSE.cooldownKey() == AzatothCombat.Move.TELEPORT
                    && AzatothCombat.Move.TELEPORT_FAR.cooldownKey() == AzatothCombat.Move.TELEPORT
                    && AzatothCombat.Move.GIGA.cooldownKey() == AzatothCombat.Move.GIGA, "Cooldown key ownership");
            check(AzatothCombat.Move.GIGA.cooldown(mode, true, false) == 640
                    && AzatothCombat.Move.COLUMNS.cooldown(mode, true, true) == AzatothTuning.COLUMN_COOLDOWN,
                    "Fixed GIGA and COLUMNS cadence");
        }
        check(PantheonMode.ASCENSION_3.bossHealth(AzatothTuning.health(1)) == 900, "Azatoth Ascension III solo");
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
