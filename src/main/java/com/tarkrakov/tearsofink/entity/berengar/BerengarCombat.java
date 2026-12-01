package com.tarkrakov.tearsofink.entity.berengar;

import static com.tarkrakov.tearsofink.entity.berengar.BerengarTuning.*;

import net.minecraft.world.phys.Vec3;

final class BerengarCombat {
    enum HealthEvent { NONE, EMPOWER, FINALE }

    record Window(float open, float close) {
        boolean spans(float previous, float now) { return now >= open && previous < close; }
    }

    private BerengarCombat() {}

    static Window slash(int strike) {
        float offset = .75f * strike;
        return new Window(offset + SLASH_OPEN, offset + SLASH_CLOSE);
    }

    static HealthEvent healthEvent(float next, float max, boolean phaseTwo) {
        if (!phaseTwo && next <= max * PHASE_THRESHOLD) return HealthEvent.EMPOWER;
        return next <= 0 ? HealthEvent.FINALE : HealthEvent.NONE;
    }

    static boolean crossed(float previous, float now, float instant) {
        return previous < instant && now >= instant;
    }

    static Vec3 slashAim(Vec3 boss, Vec3 target, int strike) {
        Vec3 across = new Vec3(target.z - boss.z, 0, boss.x - target.x).normalize();
        // The narrow downward strokes pass on either side of the body's forward axis.
        return target.add(across.scale(strike == 1 ? -BLADE_AIM_OFFSET : BLADE_AIM_OFFSET));
    }

    static Vec3 arc(Vec3 from, Vec3 to, double progress) {
        return from.lerp(to, progress).add(0, 11.6 * progress * (1 - progress), 0);
    }

    static float clipRate(String clip, boolean intro, boolean ranged, boolean captured, float time) {
        if (intro) return 1;
        return switch (clip) {
            case "series" -> ranged ? RANGED_RATE : captured && time < SLASH_OPEN - .001f
                    ? CAPTURE_OPENER_RATE : SERIES_RATE;
            case "hook", "hook_miss", "rupture", "dash", "leap_start", "leap_loop", "leap_land" -> COMBAT_RATE;
            default -> 1;
        };
    }

    static int jumpTicks(double length) {
        return Math.clamp((int) Math.ceil(length / LEAP_MAX_STEP), LEAP_MIN_TICKS, LEAP_MAX_TICKS);
    }

    static Vec3 combatArc(Vec3 from, Vec3 to, double progress) {
        return from.lerp(to, progress).add(0, LEAP_ARC * progress * (1 - progress), 0);
    }

    static Vec3 lead(Vec3 velocity, double ticks, double cap) {
        Vec3 offset = new Vec3(velocity.x * ticks, 0, velocity.z * ticks);
        return offset.lengthSqr() > cap * cap ? offset.normalize().scale(cap) : offset;
    }

    static int priority(Move move, double distance, double retreat, long ticksSinceUse, int timesUsed) {
        int context = switch (move) {
            case SERIES -> distance <= 3.65 ? 8 : 3;
            case HOOK -> distance >= 3.2 && distance < 5.25 ? 8 : 0;
            case RUPTURE -> distance <= RUPTURE_RADIUS ? 5 : 2;
            case LEAP -> retreat > .13 ? 9 : 3;
            case DASH -> retreat > .11 && distance < 12 ? 9 : 2;
            case INK_SERIES -> distance > 10 ? 7 : 2;
        };
        return move.weight + context + (int)Math.min(11, ticksSinceUse / 12)
                - 2 * Math.min(timesUsed, 6);
    }

    static int recoveryTicks(boolean phaseTwo, int chain) {
        return (phaseTwo ? PHASE_TWO_PAUSE : PHASE_ONE_PAUSE) + (chain >= 3 ? LONG_CHAIN_PAUSE : 0);
    }

    static boolean canRepeatOpener(boolean phaseTwo, long age) {
        return age >= (phaseTwo ? PHASE_TWO_OPENER_REPEAT_DELAY : OPENER_REPEAT_DELAY);
    }

    static double inkMinimumTravel(boolean closeSeries) {
        return closeSeries ? MELEE_REACH - INK_ORIGIN_OFFSET : 0;
    }

    static boolean frontContact(double distance, double speed, double width, double height,
                                double along, double lateral, double vertical) {
        return Math.abs(vertical) <= height && Math.abs(lateral) <= width + .26
                && along >= distance - speed - .27 && along <= distance + .35;
    }
}
