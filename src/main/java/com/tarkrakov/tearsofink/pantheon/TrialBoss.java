package com.tarkrakov.tearsofink.pantheon;

public interface TrialBoss {
    void beginFight(int players);
    int ascensionAuraStage();
    void setAscensionAuraStage(int stage);
    boolean lethalPending();
    void beginFinale();
    boolean finaleComplete();
    String combatStatus();
}
