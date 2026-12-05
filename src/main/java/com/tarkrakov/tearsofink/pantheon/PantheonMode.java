package com.tarkrakov.tearsofink.pantheon;

import java.util.List;

/** Stable storage IDs and independent modifiers for a single Sanctuary attempt. */
public enum PantheonMode {
    NORMAL("normal", 100, 100, 100, 100, 100, 100, 100, null),
    BLOODLUST("bloodlust", 140, 100, 100, 100, 100, 100, 175, null),
    FRENZY("frenzy", 100, 100, 85, 100, 100, 175, 100, null),
    ASCENSION_1("ascension_1", 125, 110, 95, 125, 150, 125, 125, NORMAL),
    ASCENSION_2("ascension_2", 150, 120, 90, 150, 200, 150, 150, ASCENSION_1),
    ASCENSION_3("ascension_3", 180, 130, 85, 175, 250, 175, 175, ASCENSION_2);

    public static final List<PantheonMode> MENU_ORDER = List.of(
            NORMAL, BLOODLUST, FRENZY, ASCENSION_1, ASCENSION_2, ASCENSION_3);
    public static final int HEALTH_CAP = 1024;

    private final String id;
    private final int health, damage, cooldown, resources, pigment, ink, blood;
    private final PantheonMode prerequisite;

    PantheonMode(String id, int health, int damage, int cooldown, int resources, int pigment,
                  int ink, int blood, PantheonMode prerequisite) {
        this.id = id;
        this.health = health;
        this.damage = damage;
        this.cooldown = cooldown;
        this.resources = resources;
        this.pigment = pigment;
        this.ink = ink;
        this.blood = blood;
        this.prerequisite = prerequisite;
    }

    /** Null denotes an explicit, unsupported ID. Legacy callers handle absent fields separately. */
    public static PantheonMode byId(String id) {
        for (PantheonMode mode : MENU_ORDER) {
            if (mode.id.equals(id)) return mode;
        }
        return null;
    }

    public String id() { return id; }
    public String translationKey() { return "pantheon.tears-of-ink.mode." + id; }
    public int healthPercent() { return health; }
    public int damagePercent() { return damage; }
    public int cooldownPercent() { return cooldown; }
    public int resourcePercent() { return resources; }
    public int pigmentPercent() { return pigment; }
    public int inkPercent() { return ink; }
    public int bloodPercent() { return blood; }
    public PantheonMode prerequisite() { return prerequisite; }

    public int ascensionAuraStage() {
        return switch (this) {
            case ASCENSION_1 -> 1;
            case ASCENSION_2 -> 2;
            case ASCENSION_3 -> 3;
            default -> 0;
        };
    }

    public double bossHealth(double partyHealth) {
        return Math.min(HEALTH_CAP, partyHealth * (health / 100.0));
    }

    public float attackDamage(float base) {
        return damage == 100 ? base : base * (damage / 100f);
    }

    public int techniqueCooldown(int ticks, int floor) {
        if (cooldown == 100) return ticks;
        return Math.max(Math.min(floor, ticks), scaledCount(ticks, cooldown));
    }

    public static int scaledCount(int count, int percent) {
        return Math.toIntExact(((long) count * percent + 50) / 100);
    }
}
