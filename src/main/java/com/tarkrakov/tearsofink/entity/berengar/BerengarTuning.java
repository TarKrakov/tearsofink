package com.tarkrakov.tearsofink.entity.berengar;

/** First playtest settings. Windows are seconds on the authored clips. */
public final class BerengarTuning {
    private BerengarTuning() {}
    public static final float SCALE = .83f;
    static final float HEALTH = 470, ARMOR = 8, TOUGHNESS = 3;
    static final float PHASE_THRESHOLD = .30f, PHASE_RECOVERY = .50f;
    // Second playtest: lower damage, higher pressure. Preserve accepted empower/death.
    static final float DAMAGE_FACTOR = 1f / 1.5f;
    static final float SLASH_DAMAGE = 13 * DAMAGE_FACTOR, DOUBLE_DAMAGE = 17 * DAMAGE_FACTOR, HOOK_DAMAGE = 3 * DAMAGE_FACTOR;
    static final float DASH_DAMAGE = 5 * DAMAGE_FACTOR, RUPTURE_DAMAGE = 15 * DAMAGE_FACTOR;
    static final float FRONT_DAMAGE = 13 * DAMAGE_FACTOR, LEAP_DAMAGE = 19 * DAMAGE_FACTOR;
    static final float EMPOWER_DAMAGE = 5, INK_DAMAGE = 11 * DAMAGE_FACTOR, SLAM_INK_DAMAGE = 5 * DAMAGE_FACTOR;
    static final double MELEE_REACH = 5.3, HOOK_REACH = 7.0, LEAP_REACH = 15;
    static final double RUPTURE_RADIUS = 6.5, FRONT_RANGE = 16, FRONT_WIDTH = 2.6;
    static final double LEAP_RADIUS = 5.0, EMPOWER_RADIUS = 6.5;
    static final double RUPTURE_INK_RADIUS = 7.5, LEAP_INK_RADIUS = 6.5;
    static final double DASH_SPEED = 1.65, DASH_STOP_RANGE = 3.2;
    static final float DASH_OPEN = .08f, DASH_CLOSE = .92f;
    static final double WALK_SPEED = .40, RUN_SPEED = .64, FRONT_SPEED = 1.15;
    public static final double INK_SPEED = 1.05, INK_RANGE = 24;
    public static final float SLASH_SIZE = 3.2f, EMPOWER_RADIUS_VISUAL = (float) EMPOWER_RADIUS;
    static final int COMBAT_RATE = 2, PHASE_ONE_PAUSE = 10, PHASE_TWO_PAUSE = 6, CHAIN_BUDGET = 5;
    static final float SLASH_OPEN = .48f, SLASH_CLOSE = .65f, HOOK_OPEN = .53f, HOOK_CLOSE = .75f;
    static final float RUPTURE_IMPACT = 2.65f, LEAP_IMPACT = .25f, EMPOWER_IMPACT = .80f;
    public static final float SWORD_RELEASE = 2.70f;
    public static final float DEATH_COMPLETE = 9.35f;
    static final double BLADE_AIM_OFFSET = 1.05;
    static final double RUPTURE_REACH = 12, DASH_REACH = 20;
    static final double LEAP_MINIMUM = 9, DASH_MINIMUM = 4.5, INK_MINIMUM = 6;
    static final float ALT_SERIES_CHANCE = .35f, INK_DASH_CHANCE = .90f, SERIES_RUPTURE_CHANCE = .75f;
    static final double SLASH_PAD = .48, SLASH_VERTICAL_PAD = .68, HOOK_PAD = .70, HOOK_VERTICAL_PAD = .95;
    static final double SLASH_HALF_WIDTH = 1.05, DOUBLE_HALF_WIDTH = 1.50, HOOK_HALF_WIDTH = 1.65;

    enum Move {
        SERIES(0, MELEE_REACH, 6, 32, 24),
        HOOK(0, HOOK_REACH, 5, 55, 40),
        RUPTURE(0, RUPTURE_REACH, 3, 85, 65),
        LEAP(LEAP_MINIMUM, LEAP_REACH, 1, 150, 115),
        DASH(DASH_MINIMUM, DASH_REACH, 5, 42, 30),
        INK_SERIES(INK_MINIMUM, INK_RANGE, 4, 85, 70);

        final double minimum, maximum;
        final int weight, firstCooldown, secondCooldown;

        Move(double minimum, double maximum, int weight, int firstCooldown, int secondCooldown) {
            this.minimum = minimum;
            this.maximum = maximum;
            this.weight = weight;
            this.firstCooldown = firstCooldown;
            this.secondCooldown = secondCooldown;
        }

        boolean inRange(double distance) { return distance > minimum && distance <= maximum; }
    }

    static float partyHealth(int players) {
        int extra = Math.max(0, players - 1);
        return (float) Math.min(1024, HEALTH + 145 * Math.min(extra, 3) + 115 * (1 - Math.pow(.72, Math.max(0, extra - 3))));
    }
}
