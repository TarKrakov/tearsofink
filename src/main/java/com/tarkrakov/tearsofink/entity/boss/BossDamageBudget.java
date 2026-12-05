package com.tarkrakov.tearsofink.entity.boss;

import java.util.IdentityHashMap;
import java.util.Map;

/** One health-loss budget per boss and server tick, with a smaller budget per pet explosion. */
public final class BossDamageBudget {
    private static final double HIT_FRACTION = 0.10;
    private static final double PET_EXPLOSION_FRACTION = 0.05;

    private int tick;
    private double spent;
    private final Map<Object, Double> explosionLoss = new IdentityHashMap<>();

    public float limit(int currentTick, float health, float maxHealth, float proposedHealth, Object explosion) {
        if (tick != currentTick) {
            tick = currentTick;
            spent = 0;
            explosionLoss.clear();
        }
        if (Float.isNaN(proposedHealth) || proposedHealth >= health) return health;
        double available = maxHealth * HIT_FRACTION - spent;
        if (explosion != null) {
            double remaining = maxHealth * PET_EXPLOSION_FRACTION - explosionLoss.getOrDefault(explosion, 0.0);
            available = Math.min(available, remaining);
        }
        if (available <= 0) return health;
        double minimumHealth = Math.max(0, health - available);
        float rounded = (float) minimumHealth;
        if (rounded < minimumHealth) rounded = Math.nextUp(rounded);
        return Math.max(proposedHealth, rounded);
    }

    public void account(double loss, Object explosion) {
        if (loss == 0 || !Double.isFinite(loss)) return;
        spent += loss;
        if (explosion != null) explosionLoss.merge(explosion, loss, Double::sum);
    }
}
