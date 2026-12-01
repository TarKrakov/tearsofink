package com.tarkrakov.tearsofink.pantheon;

public interface TrialBoss {
    void beginFight(int players);
    boolean lethalPending();
    void beginFinale();
    boolean finaleComplete();
    String combatStatus();
}
