package com.tarkrakov.tearsofink.entity.berengar;

import com.tarkrakov.tearsofink.pantheon.PantheonMode;

import java.util.List;

/** Playtest settings. Contact times are in authored clip seconds. */
public final class BerengarTuning {
    private BerengarTuning() {}

    public static final float SCALE = .83f;
    static final float HEALTH = 470, ARMOR = 8, TOUGHNESS = 3;
    static final float PHASE_THRESHOLD = .30f, PHASE_RECOVERY = .50f;
    static final float DAMAGE_SCALE = 2f / 3;
    static final float SLASH_DAMAGE = 13 * DAMAGE_SCALE, DOUBLE_DAMAGE = 17 * DAMAGE_SCALE;
    static final float HOOK_DAMAGE = 3 * DAMAGE_SCALE, DASH_DAMAGE = 5 * DAMAGE_SCALE;
    static final float RUPTURE_DAMAGE = 15 * DAMAGE_SCALE, FRONT_DAMAGE = 13 * DAMAGE_SCALE;
    static final float LEAP_DAMAGE = 19 * DAMAGE_SCALE, INK_DAMAGE = 11 * DAMAGE_SCALE;
    static final float EMPOWER_DAMAGE = 5, SLAM_INK_DAMAGE = 2;
    static final float HOOK_INK_DAMAGE = 1, DASH_INK_DAMAGE = 2, CLOSE_INK_DAMAGE = 5;
    static final float INK_BURST_SCALE = 1.18f;
    static final float HOOK_INK_RADIUS = 2.4f * INK_BURST_SCALE, DASH_INK_RADIUS = 2.6f * INK_BURST_SCALE;
    static final double MELEE_REACH = 4.7, HOOK_REACH = 6, LEAP_REACH = 15;
    static final double RUPTURE_RADIUS = 6.5, FRONT_RANGE = 16, FRONT_WIDTH = 2.3;
    static final double LEAP_RADIUS = 4.4, EMPOWER_RADIUS = 6.5;
    static final float RUPTURE_INK_RADIUS = 5.4f * INK_BURST_SCALE, LEAP_INK_RADIUS = 5f * INK_BURST_SCALE;
    static final double WALK_SPEED = .22, RUN_SPEED = .35, FRONT_SPEED = .62;
    static final double DASH_SPEED = .78, DASH_CAP = 7, DASH_STOP_DISTANCE = 3.75, DASH_MIN_TRAVEL = 1.15;
    static final float DASH_LAUNCH = .10f, DASH_END = 1f;
    static final int STOMP_HITS = 3, STOMP_WINDUP = 8, STOMP_RETRY = 14;
    static final double STOMP_WINDUP_GAP = 3.25;
    public static final double INK_SPEED = .72, INK_RANGE = 24;
    static final double CLOSE_INK_RANGE = 16, INK_ORIGIN_OFFSET = 1.3;
    static final float INK_STROKE_SCALE = 1.35f;
    static final double INK_HEIGHT = 1.75 * INK_STROKE_SCALE;
    public static final float SLASH_SIZE = 3.2f * INK_STROKE_SCALE, EMPOWER_RADIUS_VISUAL = (float) EMPOWER_RADIUS;
    static final int PHASE_ONE_PAUSE = 18, PHASE_TWO_PAUSE = 11, LONG_CHAIN_PAUSE = 8, CHAIN_BUDGET = 5;
    static final float COMBAT_RATE = 2f, SERIES_RATE = 1.28f, CAPTURE_OPENER_RATE = 1f;
    static final float RANGED_RATE = 1.45f;
    static final float SLASH_OPEN = .50f, SLASH_CLOSE = .60f, HOOK_OPEN = .55f, HOOK_CLOSE = .75f;
    static final float RUPTURE_IMPACT = 2.65f, LEAP_IMPACT = .25f, EMPOWER_IMPACT = .80f;
    static final float LEAP_LOCK = .60f, RUPTURE_LINK = 3.15f;
    static final float RUPTURE_TRIO_LINK = 3.55f;
    static final float RUPTURE_SECOND_RATE = 2.4f, RUPTURE_THIRD_RATE = 2.9f;
    static final double LEAP_MAX_STEP = .95, LEAP_ARC = 8.4, MAX_TARGET_LEAD = 5.0;
    static final int LEAP_MIN_TICKS = 10, LEAP_MAX_TICKS = 17;
    static final float DOMINATION_FIRST_RATE = 2.2f, DOMINATION_SECOND_RATE = 2.7f, DOMINATION_THIRD_RATE = 3.2f;
    static final int DOMINATION_FASTEST_FLIGHT = 8;
    static final float DOMINATION_LAND_END = 1.35f, DOMINATION_DAMAGE = 7f;
    static final float HOOK_LOCK = .40f, SLASH_LOCK = .27f;
    static final float HOOK_MISS_REJOIN = .733333f;
    static final int PULL_TICKS = 5, TARGET_SAMPLE_TICKS = 12;
    static final double PULL_RANGE = 3.35, PULL_MAX_SPEED = .62, BLADE_AIM_OFFSET = 1.05;
    static final double HOOK_TOLERANCE = .24, SLASH_TOLERANCE = .075;
    static final double RUPTURE_REACH = 11, DASH_REACH = 15;
    static final double LEAP_MINIMUM = 6, DASH_MINIMUM = 5.1, INK_MINIMUM = 6.5;
    static final int HISTORY_DECAY_TICKS = 150;
    static final int OPENER_REPEAT_DELAY = 64, PHASE_TWO_OPENER_REPEAT_DELAY = 52;
    static final int SPECIAL_CHAIN_RECOVERY = 7, SPECIAL_CHAIN_REST = 72;
    static final float PURSUIT_CUT_DAMAGE = 7.5f, PURSUIT_CUTS_END = 1.45f, VOLLEY_DAMAGE = 6f;
    static final double PURSUIT_RESET_SPEED = .23;
    static final int PURSUIT_RESET_TICKS = 9;
    static final float PHASE_TWO_HOOK_MISS_END = 2.60f, PHASE_TWO_LEAP_LAND_END = 2.00f;
    public static final float SWORD_RELEASE = 2.70f;
    public static final float DEATH_COMPLETE = 9.35f;

    enum Move {
        SERIES(0, MELEE_REACH, 7, 45, 32, 38, 27),
        HOOK(2.6, HOOK_REACH, 6, 82, 58, 70, 49),
        RUPTURE(0, RUPTURE_REACH, 5, 95, 66, 81, 56),
        LEAP(LEAP_MINIMUM, LEAP_REACH, 5, 115, 82, 98, 70),
        DASH(DASH_MINIMUM, DASH_REACH, 6, 92, 65, 78, 55),
        INK_SERIES(INK_MINIMUM, INK_RANGE, 6, 128, 91, 128, 77),
        RUPTURE_TRIO(0, 9.5, 6, 220, 175, RUPTURE, RUPTURE, RUPTURE),
        DOUBLE_PURSUIT(DASH_MINIMUM, 12.5, 6, 0, 205, DASH, HOOK, SERIES, DASH, HOOK, SERIES),
        INK_VOLLEY(9, INK_RANGE, 6, 0, 236, INK_SERIES, INK_SERIES, INK_SERIES),
        STOMP(2.2, 7.8, 7, 0, 240),
        DOMINATION(8.5, LEAP_REACH, 7, 0, 215, LEAP, LEAP, LEAP);

        final double minimum, maximum;
        final int weight, firstCooldown, secondCooldown, firstFloor, secondFloor;
        final List<Move> steps;

        Move(double minimum, double maximum, int weight, int firstCooldown, int secondCooldown, Move... steps) {
            this(minimum, maximum, weight, firstCooldown, secondCooldown, firstCooldown, secondCooldown, steps);
        }

        Move(double minimum, double maximum, int weight, int firstCooldown, int secondCooldown,
             int firstFloor, int secondFloor, Move... steps) {
            this.minimum = minimum;
            this.maximum = maximum;
            this.weight = weight;
            this.firstCooldown = firstCooldown;
            this.secondCooldown = secondCooldown;
            this.firstFloor = firstFloor;
            this.secondFloor = secondFloor;
            this.steps = List.of(steps);
        }

        boolean inRange(double distance) { return distance >= minimum && distance <= maximum; }

        boolean availableInPhase(boolean phaseTwo) {
            return phaseTwo || switch (this) {
                case INK_SERIES, DOUBLE_PURSUIT, INK_VOLLEY, STOMP, DOMINATION -> false;
                default -> true;
            };
        }

        int cooldown(PantheonMode mode, boolean second) {
            int base = second ? secondCooldown : firstCooldown;
            return special() ? base : mode.techniqueCooldown(base, second ? secondFloor : firstFloor);
        }

        boolean special() { return this == STOMP || !steps.isEmpty(); }

        int continuationSlots() {
            return switch (this) {
                case DASH -> 2;
                case HOOK, RUPTURE -> 1;
                default -> 0;
            };
        }

        boolean fits(int techniquesAlreadyStarted) {
            if (special()) return techniquesAlreadyStarted == 0;
            return techniquesAlreadyStarted + 1 + continuationSlots() <= CHAIN_BUDGET;
        }
    }

    static float partyHealth(int players) {
        int extra = Math.max(0, players - 1);
        return (float) Math.min(1024, HEALTH + 145 * Math.min(extra, 3) + 115 * (1 - Math.pow(.72, Math.max(0, extra - 3))));
    }
}
