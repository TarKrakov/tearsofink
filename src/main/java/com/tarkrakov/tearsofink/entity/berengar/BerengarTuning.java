package com.tarkrakov.tearsofink.entity.berengar;

/** First playtest settings. Windows are seconds on the authored clips. */
public final class BerengarTuning {
    private BerengarTuning() {}
    public static final float SCALE = .83f;
    static final float HEALTH = 470, ARMOR = 8, TOUGHNESS = 3;
    static final float PHASE_THRESHOLD = .30f, PHASE_RECOVERY = .50f;
    static final float SLASH_DAMAGE = 13, DOUBLE_DAMAGE = 17, HOOK_DAMAGE = 3;
    static final float DASH_DAMAGE = 5, RUPTURE_DAMAGE = 15, FRONT_DAMAGE = 13, LEAP_DAMAGE = 19;
    static final float EMPOWER_DAMAGE = 5, INK_DAMAGE = 11;
    static final double MELEE_REACH = 4.7, HOOK_REACH = 6.7, LEAP_REACH = 15;
    static final double RUPTURE_RADIUS = 6.5, FRONT_RANGE = 16, FRONT_WIDTH = 2.3;
    static final double LEAP_RADIUS = 4.4, EMPOWER_RADIUS = 6.5, DASH_SPEED = .54;
    static final double WALK_SPEED = .20, RUN_SPEED = .32, FRONT_SPEED = .62;
    public static final double INK_SPEED = .72, INK_RANGE = 24;
    public static final float SLASH_SIZE = 3.2f, EMPOWER_RADIUS_VISUAL = (float) EMPOWER_RADIUS;
    static final int PHASE_ONE_PAUSE = 28, PHASE_TWO_PAUSE = 16, CHAIN_BUDGET = 5;
    static final float SLASH_OPEN = .50f, SLASH_CLOSE = .60f, HOOK_OPEN = .55f, HOOK_CLOSE = .75f;
    static final float RUPTURE_IMPACT = 2.65f, LEAP_IMPACT = .25f, EMPOWER_IMPACT = .80f;
    public static final float SWORD_RELEASE = 2.70f;
    public static final float DEATH_COMPLETE = 9.35f;
    static final double BLADE_AIM_OFFSET = 1.05;
    static final double RUPTURE_REACH = 12, DASH_REACH = 17;
    static final double LEAP_MINIMUM = 6, DASH_MINIMUM = 5, INK_MINIMUM = 6;
    static final float ALT_SERIES_CHANCE = .28f, INK_DASH_CHANCE = .50f;
    static final float FIRST_DASH_HOOK_CHANCE = .52f, SECOND_DASH_HOOK_CHANCE = .78f;

    enum Move {
        SERIES(0, MELEE_REACH, 5, 45, 45),
        HOOK(0, HOOK_REACH, 3, 90, 65),
        RUPTURE(0, RUPTURE_REACH, 3, 135, 100),
        LEAP(LEAP_MINIMUM, LEAP_REACH, 2, 135, 100),
        DASH(DASH_MINIMUM, DASH_REACH, 2, 90, 65),
        INK_SERIES(INK_MINIMUM, INK_RANGE, 4, 145, 145);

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
