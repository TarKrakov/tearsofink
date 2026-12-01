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
        require(BerengarCombat.hookMissStartTick() / 20f >= .733f, "miss begins after the common swing");
        for (int strike = 0; strike < 3; strike++) {
            var window = BerengarCombat.slash(strike);
            require(window.spans(window.open() - .05f, window.close() + .05f), "missed tick spans contact");
            require(!window.spans(window.close(), window.close() + .05f), "closed window stays closed");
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

    private static Vector3f position(Matrix4f transform) {
        return transform.transformPosition(0, 0, -60, new Vector3f());
    }

    private static void require(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
}
