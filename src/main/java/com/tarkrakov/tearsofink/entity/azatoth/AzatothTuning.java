package com.tarkrakov.tearsofink.entity.azatoth;

import net.minecraft.world.phys.Vec3;

public final class AzatothTuning {
    public static final int HEALTH = 500, CRYSTAL_HP = 30;
    public static final float THRESHOLD = .50f;
    public static final double LOW_HEIGHT = .34, HIGH_HEIGHT = 5.55, SPEED = .24, DASH_DISTANCE = 5.2;
    public static final double SECOND_SPEED = .32;
    public static final double FLOOR = 82;
    public static final float ORB_DAMAGE = 9, ZONE_DAMAGE = 7, REPULSE_DAMAGE = 12, BEAM_DAMAGE = 15;
    public static final float COLUMN_DAMAGE = 12, GIGA_DAMAGE = 18;
    public static final double REPULSE_PUSH_SCALE = 2.5;
    public static final double ORB_SPEED = .54, RANGE = 26, ZONE_RADIUS = 2.5, REPULSE_RADIUS = 9;
    public static final double REPULSE_DOT = Math.cos(Math.toRadians(50)), BEAM_RADIUS = .9;
    public static final double COLUMN_RADIUS = 1.15, COLUMN_SPEED = .14, SKY_HEIGHT = FLOOR + 11.21;
    public static final double GIGA_RADIUS = 2.2;
    public static final int FIRST_TELEPORT_TICKS = 100, FIRST_DASH_TICKS = 160, FIRST_REPULSE_TICKS = 160;
    public static final int BEAM_TICKS = 30, BEAM_CONTACT_TICKS = 12;
    public static final int COLUMN_WARNING = 20, COLUMN_DURATION = 48, COLUMN_COOLDOWN = 112;
    public static final int ZONE_TICKS = 56;
    public static final int[] ZONE_PULSES = {16, 34, 52};
    public static final float[] ORB_MARKS = {.85f, 1.70f, 2.70f};
    public static final float SNAP = .95f, FLICK = 1.10f, VOID = 1.50f, BEAM = 2.35f;
    public static final float CRYSTALS = 2, CIRCLES = 2.5f;
    private AzatothTuning() {}

    static int health(int players) {
        int extra = Math.max(0, players - 1);
        return Math.min(1024, HEALTH + 130 * Math.min(extra, 3) + 56 * Math.max(0, extra - 3));
    }

    static int crystalHealth(int players) {
        return Math.min(55, CRYSTAL_HP + 5 * Math.max(0, players - 1));
    }

    static boolean crossed(float before, float current, float mark) {
        return before < mark && mark <= current;
    }

    static int columns(int players) { return Math.min(4, players); }

    static Vec3 columnStep(Vec3 at, Vec3 target) {
        var delta = target.subtract(at).multiply(1, 0, 1);
        return at.add(delta.lengthSqr() <= COLUMN_SPEED * COLUMN_SPEED ? delta : delta.normalize().scale(COLUMN_SPEED));
    }
}
