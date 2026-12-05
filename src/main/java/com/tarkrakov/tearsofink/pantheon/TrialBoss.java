package com.tarkrakov.tearsofink.pantheon;

public interface TrialBoss {
    void beginFight(int players);
    int ascensionAuraStage();
    void setAscensionAuraStage(int stage);
    /** Client-side fade for scripted finales, sampled at the render time. */
    default float ascensionAuraVisibility(float partialTick) { return 1; }

    boolean lethalPending();
    void beginFinale();
    boolean finaleComplete();
    String combatStatus();
}
