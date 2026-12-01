package com.tarkrakov.tearsofink.entity.berengar;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BerengarPoseTest {
    public static void main(String[] args) {
        combat();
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

    private static void combat() {
        require(BerengarCombat.healthEvent(-900, 470, false) == BerengarCombat.HealthEvent.EMPOWER,
                "burst damage cannot skip the threshold");
        require(BerengarCombat.healthEvent(235, 470, true) == BerengarCombat.HealthEvent.NONE,
                "second phase does not trigger again");
        require(BerengarCombat.healthEvent(0, 470, true) == BerengarCombat.HealthEvent.FINALE,
                "phase two can commit a deferred finale");
        require(BerengarTuning.partyHealth(1) == 470 && BerengarTuning.partyHealth(2) == 615
                && BerengarTuning.partyHealth(500) <= 1024, "party health");
        require(BerengarTuning.PHASE_RECOVERY == .5f, "heal to half of maximum");
        for (String clip : new String[]{"series", "hook", "hook_miss", "rupture", "dash", "leap_start", "leap_loop", "leap_land", "walk", "run"})
            require(BerengarCombat.clipRate(clip, false) == 2, "combat clip speed doubled: " + clip);
        require(BerengarCombat.clipRate("death", false) == 1 && BerengarCombat.clipRate("empower", false) == 1
                && BerengarCombat.clipRate("leap_loop", true) == 1, "approved finale, transition and entrance unchanged");
        require(Math.abs(BerengarTuning.SLASH_DAMAGE * 1.5f - 13) < .001f
                && Math.abs(BerengarTuning.LEAP_DAMAGE * 1.5f - 19) < .001f, "combat damage reduced by factor 1.5");
        require(BerengarCombat.dashTravel(0, 1, 2) > 13
                && BerengarCombat.dashTravel(.92f, 1, 2) == 0, "long dash only within movement window");
        require(BerengarCombat.flightTicks(15, false) < BerengarCombat.flightTicks(15, true), "shorter attack flight");
        Vec3 forward = new Vec3(0, 0, 1);
        require(BerengarCombat.groundContact(Vec3.ZERO, forward, new Vec3(0, 0, 4), 5.3, 1.05, 1.8), "center gap");
        require(!BerengarCombat.groundContact(Vec3.ZERO, forward, new Vec3(0, 0, -2), 5.3, 1.05, 1.8), "no rear contact");
        require(!BerengarCombat.groundContact(Vec3.ZERO, forward, new Vec3(3.5, 0, 3), 5.3, 1.05, 1.8), "side escape");
        require(!BerengarCombat.groundContact(Vec3.ZERO, forward, new Vec3(0, 3, 3), 5.3, 1.05, 1.8), "vertical escape");
        require(BerengarCombat.hookMissStartTick() / 20f >= .733f, "miss begins after the common swing");
        for (int strike = 0; strike < 3; strike++) {
            var window = BerengarCombat.slash(strike);
            require(window.spans(window.open() - .05f, window.close() + .05f), "missed tick spans contact");
            require(!window.spans(window.close(), window.close() + .05f), "closed window stays closed");
        }
        for (int strike = 0; strike < 3; strike++) {
            Vec3 target = new Vec3(0, 0, 3.3);
            Vec3 direction = BerengarCombat.slashAim(Vec3.ZERO, target, strike);
            float yaw = (float) Math.atan2(-direction.x, direction.z);
            Matrix4f frame = new Matrix4f().rotateY((float) Math.PI - yaw)
                    .scale(-BerengarTuning.SCALE / 16, -BerengarTuning.SCALE / 16, BerengarTuning.SCALE / 16)
                    .translate(0, -24, 0);
            var box = new net.minecraft.world.phys.AABB(-.46, 0, 2.84, .46, 1.95, 3.76);
            require(canCutTarget(strike, frame, box), "authored stroke can hit a centered player: " + strike);
        }
        Vec3 from = new Vec3(0, 5, 0), to = new Vec3(8, 5, 0);
        require(BerengarCombat.arc(from, to, 0).equals(from) && BerengarCombat.arc(from, to, 1).equals(to)
                && BerengarCombat.arc(from, to, .5).y > 7.5, "jump starts and ends on the floor");
        require(BerengarCombat.frontContact(10, .7, 2, 1, 9.5, 1.8, .8), "wave crosses a valid target");
        require(!BerengarCombat.frontContact(10, .7, 2, 1, 9.5, 2.4, .8), "side dodge");
        require(!BerengarCombat.frontContact(10, .7, 2, 1, 9.5, 1.8, 1.4), "vertical clearance");
        require(BerengarTuning.SWORD_RELEASE >= 2.5f && BerengarTuning.SWORD_RELEASE <= 2.75f
                && BerengarTuning.DEATH_COMPLETE > 7.5f, "death release and held finish");
        require(BerengarCombat.crossed(2.65f, 2.75f, BerengarTuning.SWORD_RELEASE)
                && !BerengarCombat.crossed(2.75f, 2.80f, BerengarTuning.SWORD_RELEASE), "release occurs once");
    }

    private static boolean canCutTarget(int strike, Matrix4f frame, net.minecraft.world.phys.AABB box) {
        var contact = BerengarCombat.slash(strike);
        for (int sword = 0; sword < 2; sword++) {
            if (strike < 2 && sword != strike) continue;
            for (float time = contact.open(); time <= contact.close(); time += .005f) {
                Matrix4f blade = new Matrix4f(frame).mul(
                        BerengarPose.series(time).transform(sword == 0 ? "r_sword" : "l_sword"));
                for (float[] cube : BerengarExport.CUTTING_BOXES[sword]) {
                    for (int longitudinal = 0; longitudinal <= 16; longitudinal++) {
                        for (int height = 0; height <= 2; height++) {
                            var point = blade.transformPosition(0, cube[1] + cube[4] * height / 2,
                                    cube[2] + cube[5] * longitudinal / 16, new Vector3f());
                            if (box.contains(point.x, point.y, point.z)) return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    private static Vector3f position(Matrix4f transform) {
        return transform.transformPosition(0, 0, -60, new Vector3f());
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
