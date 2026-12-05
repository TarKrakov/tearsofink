package com.tarkrakov.tearsofink.entity.berengar;

import static com.tarkrakov.tearsofink.entity.berengar.BerengarTuning.*;

import java.util.List;
import com.tarkrakov.tearsofink.pantheon.PantheonMode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class BerengarPoseTest {
    public static void main(String[] args) {
        combat();
        secondPass();
        inkPressure();
        specialCombos();
        stompAndDomination();
        renderingAcrossPackets();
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
        for (PantheonMode mode : PantheonMode.MENU_ORDER) {
            for (int players : new int[]{1, 2, 4, 6, 32}) {
                float base = BerengarTuning.partyHealth(players);
                require(Math.abs(mode.bossHealth(base) - Math.min(1024, base * (mode.healthPercent() / 100.0))) < .001,
                        "Berengar mode health for " + players);
            }
            for (var move : BerengarTuning.Move.values()) {
                require(move.cooldown(PantheonMode.NORMAL, false) == move.firstCooldown
                        && move.cooldown(PantheonMode.NORMAL, true) == move.secondCooldown, "Normal named cooldowns");
                require(move.cooldown(mode, true) >= move.secondFloor, "Berengar technique floor");
                if (move.special()) require(move.cooldown(mode, true) == move.secondCooldown, "Special cooldown unchanged");
            }
        }
        require(PantheonMode.ASCENSION_3.bossHealth(BerengarTuning.partyHealth(1)) == 846,
                "Berengar Ascension III solo");
        require(BerengarTuning.partyHealth(1) == 470 && BerengarTuning.partyHealth(2) == 615
                && BerengarTuning.partyHealth(500) <= 1024, "party health");
        require(BerengarTuning.PHASE_RECOVERY == .5f, "heal to half of maximum");
        require(BerengarTuning.HOOK_MISS_REJOIN >= .733f, "miss begins after the common swing");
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

    private static void secondPass() {
        for (String clip : new String[]{"hook", "hook_miss", "dash", "rupture", "leap_start", "leap_loop", "leap_land"}) {
            require(BerengarCombat.clipRate(clip, false, false, false, 0) >= 2, "accelerated " + clip);
            require(BerengarCombat.clipRate(clip, true, false, false, 0) == 1, "original intro " + clip);
        }
        require(BerengarCombat.clipRate("empower", false, false, false, 0) == 1
                && BerengarCombat.clipRate("death", false, false, false, 0) == 1, "accepted clip timing");
        require((.75f - (BerengarTuning.SLASH_CLOSE - BerengarTuning.SLASH_OPEN)) * 20
                / BerengarTuning.SERIES_RATE >= 10, "minimum real-tick separation of melee windows");
        require(BerengarTuning.SLASH_OPEN * 20 / BerengarTuning.CAPTURE_OPENER_RATE >= 10,
                "capture and first cut use regular hurt cooldown");
        require(BerengarTuning.DASH_CAP <= 7 && BerengarTuning.DASH_SPEED < .8, "dash physical cap");
        require(BerengarTuning.Move.DASH.fits(2) && !BerengarTuning.Move.DASH.fits(3), "reserve dash successors");
        require(BerengarTuning.Move.RUPTURE.fits(3) && !BerengarTuning.Move.RUPTURE.fits(4), "reserve rupture leap");
        require(BerengarCombat.priority(BerengarTuning.Move.LEAP, 10, .2, 100, 0)
                > BerengarCombat.priority(BerengarTuning.Move.LEAP, 10, 0, 100, 0), "retreat increases leap priority");
        require(BerengarCombat.jumpTicks(15) < 25 && 15.0 / BerengarCombat.jumpTicks(15)
                <= BerengarTuning.LEAP_MAX_STEP, "faster flight still bounded");
        require(BerengarCombat.lead(new Vec3(.4, 1, .2), 20, 5).length() <= 5.0001, "lead capped");
        require(BerengarTuning.HOOK_DAMAGE + 2 * BerengarTuning.SLASH_DAMAGE + BerengarTuning.DOUBLE_DAMAGE < 31,
                "hook chain damage before defense");
        require(BerengarTuning.LEAP_DAMAGE + BerengarTuning.SLAM_INK_DAMAGE < 15, "combined phase-two landing damage");

        Vec3 capture = new Vec3(0, 0, BerengarTuning.PULL_RANGE);
        AABB player = playerBox(capture);
        for (int strike = 0; strike < 3; strike++) {
            Vec3 look = BerengarCombat.slashAim(Vec3.ZERO, capture, strike);
            float yaw = (float)Math.toDegrees(Math.atan2(-look.x, look.z));
            var window = BerengarCombat.slash(strike);
            int sword = strike == 1 ? 1 : 0;
            require(bladeHits("series", sword, yaw, window.open(), window.close(),
                    player.inflate(BerengarTuning.SLASH_TOLERANCE)), "runtime cuboid contact after capture " + strike);
            require(!bladeHits("series", sword, yaw, window.open(), window.close(),
                    player.move(2.5, 0, 0)), "sidestep after lock " + strike);
        }
        require(bladeHits("hook", 0, 0, BerengarTuning.HOOK_OPEN, BerengarTuning.HOOK_CLOSE,
                        playerBox(new Vec3(-.8, 0, 4)))
                && bladeHits("hook", 1, 0, BerengarTuning.HOOK_OPEN, BerengarTuning.HOOK_CLOSE,
                        playerBox(new Vec3(.8, 0, 4))), "both authored hook blades contact a standing player");
        require(!bladeHits("hook", 0, 0, BerengarTuning.HOOK_OPEN, BerengarTuning.HOOK_CLOSE,
                playerBox(new Vec3(0, 0, -4))), "hook does not cover behind the boss");
    }

    private static void inkPressure() {
        require(BerengarCombat.recoveryTicks(false, 1) == 18 && BerengarCombat.recoveryTicks(true, 1) == 11,
                "short neutral recoveries");
        require(BerengarCombat.recoveryTicks(true, 3) == 19, "long chain retains a punish window");
        require(!BerengarCombat.canRepeatOpener(true, 51) && BerengarCombat.canRepeatOpener(true, 52),
                "sole opener fallback has a real cooldown");
        require(BerengarCombat.inkMinimumTravel(true) + BerengarTuning.INK_ORIGIN_OFFSET
                == BerengarTuning.MELEE_REACH && BerengarCombat.inkMinimumTravel(false) == 0,
                "supplemental shots leave the close contact to steel");
        require(BerengarTuning.CLOSE_INK_DAMAGE < BerengarTuning.INK_DAMAGE
                && BerengarTuning.CLOSE_INK_RANGE < BerengarTuning.INK_RANGE, "distinct dedicated ink series");
        require(BerengarTuning.HOOK_DAMAGE + BerengarTuning.HOOK_INK_DAMAGE
                + 2 * BerengarTuning.SLASH_DAMAGE + BerengarTuning.DOUBLE_DAMAGE < 32,
                "captured chain base damage ceiling");
    }

    private static void specialCombos() {
        require(Move.RUPTURE_TRIO.availableInPhase(false)
                && Move.RUPTURE_TRIO.steps.equals(List.of(Move.RUPTURE, Move.RUPTURE, Move.RUPTURE)),
                "three Ruptures in either phase");
        require(!Move.DOUBLE_PURSUIT.availableInPhase(false) && Move.DOUBLE_PURSUIT.availableInPhase(true)
                && Move.DOUBLE_PURSUIT.steps.equals(List.of(Move.DASH, Move.HOOK, Move.SERIES,
                        Move.DASH, Move.HOOK, Move.SERIES)),
                "two complete pursuit passes in phase two");
        require(!Move.INK_VOLLEY.availableInPhase(false) && Move.INK_VOLLEY.availableInPhase(true)
                && Move.INK_VOLLEY.steps.equals(List.of(Move.INK_SERIES, Move.INK_SERIES, Move.INK_SERIES)),
                "three ranged cycles in phase two");
        for (Move combo : List.of(Move.RUPTURE_TRIO, Move.DOUBLE_PURSUIT, Move.INK_VOLLEY))
            require(combo.fits(0) && !combo.fits(1), "special move can only open a chain: " + combo);

        int previousImpact = Integer.MAX_VALUE;
        for (int stage = 1; stage <= 3; stage++) {
            float rate = BerengarCombat.ruptureRate(stage);
            int impact = (int) Math.ceil(RUPTURE_IMPACT * 20 / rate);
            require(impact >= 18 && previousImpact - impact >= 3, "faster, telegraphed Rupture " + stage);
            require((RUPTURE_TRIO_LINK - RUPTURE_IMPACT) * 20 / rate >= 6, "recovery after impact");
            previousImpact = impact;
        }
        require(BerengarCombat.slash(1).close() < PURSUIT_CUTS_END && PURSUIT_CUTS_END < 1.50f,
                "pursuit cuts end after the second contact and before the double starts");
        require(2 * PURSUIT_CUT_DAMAGE + HOOK_DAMAGE + HOOK_INK_DAMAGE < 20 && VOLLEY_DAMAGE * 3 < 20,
                "individual special cycles leave a full-health player room to recover");
        require((PURSUIT_RESET_TICKS - 1) * PURSUIT_RESET_SPEED >= DASH_MINIMUM - PULL_RANGE
                && DASH_MINIMUM - DASH_STOP_DISTANCE >= DASH_MIN_TRAVEL, "pursuit can make room within the reset limit");
        require(Math.abs(BerengarCombat.inkWidth(2, 1) / (1.6 * 1.06 * 1.14) - 1.35) < .001
                && Math.abs(INK_HEIGHT / 1.75 - 1.35) < .001 && Math.abs(SLASH_SIZE / 3.2f - 1.35) < .001,
                "stroke visual and hitbox grow together");
        require(Math.abs(DASH_INK_RADIUS / 2.6f - 1.18) < .001 && EMPOWER_RADIUS == 6.5,
                "ink burst size without touching the phase-transition radius");
    }

    private static void stompAndDomination() {
        for (Move combo : List.of(Move.STOMP, Move.DOMINATION)) {
            require(!combo.availableInPhase(false) && combo.availableInPhase(true),
                    "only available in phase two: " + combo);
            require(combo.special() && combo.fits(0) && !combo.fits(1),
                    "only available as a special opener: " + combo);
        }
        require(STOMP_HITS == 3 && STOMP_RETRY >= 10, "three rush hits with room for vanilla hurt cooldown");
        require(Move.DOMINATION.steps.equals(List.of(Move.LEAP, Move.LEAP, Move.LEAP)),
                "domination queues three leaps independently of damage");
        int previousLength = Integer.MAX_VALUE;
        for (int stage = 1; stage <= 3; stage++) {
            float rate = BerengarCombat.dominationRate(stage);
            int windup = (int) Math.ceil(BerengarPose.duration("leap_start") * 20 / rate);
            int recovery = (int) Math.ceil(DOMINATION_LAND_END * 20 / rate);
            int length = windup + BerengarCombat.jumpTicks(2, stage) + recovery;
            require(previousLength - length >= 3, "each domination leap is shorter than the previous one");
            require(windup >= 7 && DOMINATION_LAND_END > LEAP_IMPACT, "windup and landing remain telegraphed");
            require(LEAP_REACH / BerengarCombat.jumpTicks(LEAP_REACH, stage) <= LEAP_MAX_STEP,
                    "acceleration cannot exceed the established flight cap");
            previousLength = length;
        }
        require(DOMINATION_DAMAGE + SLAM_INK_DAMAGE < LEAP_DAMAGE, "individual domination impacts are softer");
    }

    private static void renderingAcrossPackets() {
        var playback = new BerengarPlayback();
        var effects = new CompoundTag();
        var old = packet("hook", "dash", .8f, .65f, 4);
        playback.advance(old, effects);
        var outgoing = playback.frame();
        Vector3f lastHook = position(outgoing.pose(1).transform("r_sword"));

        var incoming = packet("series", "hook", .65f, .05f, 5);
        var burst = new CompoundTag();
        burst.putInt("burstAge", 0);
        incoming.putBoolean("phaseTwo", true);
        // Delivery before the entity tick used to select the new clip with the previous cursor.
        var mixedPose = BerengarPose.transition(incoming.getString("clip"), outgoing.time(1), "hook", .65f);
        require(lastHook.distance(position(mixedPose.transform("r_sword"))) > 8, "old mixed frame visibly jumps");
        require(playback.frame() == outgoing && !outgoing.phaseTwo() && outgoing.effects() == effects,
                "a packet available between ticks cannot change a render snapshot");

        playback.advance(incoming, burst);
        var series = playback.frame();
        require(series.clip().equals("series") && series.time(0) == .05f && series.phaseTwo()
                && series.effects() == burst, "clip, playhead and appearance change together");
        for (String bone : BerengarExport.BONES.keySet())
            require(outgoing.pose(1).part(bone).equals(series.pose(0).part(bone)),
                    "incoming tick starts at the displayed pose of " + bone);

        Vector3f settled = position(series.pose(1).transform("r_sword"));
        playback.advance(packet("series", "hook", .65f, .1f, 5), burst);
        require(settled.equals(position(playback.frame().pose(0).transform("r_sword"))),
                "ordinary tracking resumes without a second jump");

        var interrupted = playback.frame();
        playback.advance(packet("rupture", "series", .15f, 0, 6), effects);
        require(interrupted.pose(1).part("hand_r").equals(playback.frame().pose(0).part("hand_r")),
                "switch during an active blend starts at the actual mixed pose");

        var beforeGap = playback.frame();
        playback.advance(packet("dash", "idle", .15f, .2f, 9), effects);
        require(beforeGap.pose(1).part("main").equals(playback.frame().pose(0).part("main")),
                "skipped transitions start from the last displayed pose");

        var late = new BerengarPlayback();
        late.advance(packet("death", "idle", .5f, 7.3f, 30), effects);
        require(late.frame().pose(0).part("main").equals(BerengarPose.sample("death", 7.3f).part("main")),
                "late tracking starts at the authoritative death pose");
    }

    private static CompoundTag packet(String clip, String previous, float previousTime, float time, long sequence) {
        var tag = new CompoundTag();
        tag.putString("clip", clip);
        tag.putString("previous", previous);
        tag.putFloat("previousTime", previousTime);
        tag.putFloat("time", time);
        tag.putLong("sequence", sequence);
        tag.putFloat("rate", 2);
        return tag;
    }

    private static AABB playerBox(Vec3 feet) {
        return new AABB(-.3, 0, -.3, .3, 1.8, .3).move(feet);
    }

    private static boolean bladeHits(String clip, int sword, float yaw, float from, float to, AABB player) {
        for (float time = from; time <= to; time += .005f) {
            var pose = clip.equals("series") ? BerengarPose.series(time) : BerengarPose.sample(clip, time);
            Matrix4f frame = BerengarBladeSweep.frame(Vec3.ZERO, yaw)
                    .mul(pose.transform(sword == 0 ? "r_sword" : "l_sword"));
            for (float[] cube : BerengarExport.CUTTING_BOXES[sword])
                if (BerengarBladeSweep.contact(frame, cube, player) != null) return true;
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
