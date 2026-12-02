package com.tarkrakov.tearsofink.item;

/** First hunter set balance pass; values are shared by gameplay and tooltips. */
public final class HunterArmorTuning {
    private HunterArmorTuning() {}
    public static final int PIECES = 4;
    public static final float SPIRE_DISCOUNT = 0.20f;
    public static final float BLOOD_HEAL = 1f;
    public static final int BLOOD_INTERVAL = 100;
    public static final float INK_PER_HIT = 1f;

    public static float inkCost(float base, boolean spire) {
        return base * (spire ? 1f - SPIRE_DISCOUNT : 1f);
    }
}
