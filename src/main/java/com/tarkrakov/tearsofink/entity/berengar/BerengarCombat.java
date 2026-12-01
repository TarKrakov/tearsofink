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

    static boolean frontContact(double distance, double speed, double width, double height,
                                double along, double lateral, double vertical) {
        return Math.abs(vertical) <= height && Math.abs(lateral) <= width + .26
                && along >= distance - speed - .27 && along <= distance + .35;
    }

    static int hookMissStartTick() {
        // The end of both motions is within one game tick: .75 in hook, .7333 in hook_miss.
        return 15;
    }
}
