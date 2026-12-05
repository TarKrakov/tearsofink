package com.tarkrakov.tearsofink.entity;

/** Server timings corresponding to the authored Blockbench timeline. */
public enum SretenieClip {
    IDLE(104), WALK(72), COMBAT_WALK(41), NOTICE(62), SIT_DOWN(40), SEATED_IDLE(164),
    OFFER(69, 35), STAND_UP(40), HOWL(112, 23), WARNING(27),
    SWEEP_LEFT(43, 20), SWEEP_RIGHT(43, 20), HEAVY_SMASH(62, 32), SCREAM(49, 18),
    HURT(16), DEATH(76);

    private static final SretenieClip[] CLIPS = values();
    public final int duration;
    public final int cue;

    SretenieClip(int duration) { this(duration, -1); }

    SretenieClip(int duration, int cue) {
        this.duration = duration;
        this.cue = cue;
    }

    public static SretenieClip decode(long packed) { return CLIPS[(int) (packed & 15)]; }

    boolean attack() {
        return this == SWEEP_LEFT || this == SWEEP_RIGHT || this == HEAVY_SMASH || this == SCREAM;
    }
}
