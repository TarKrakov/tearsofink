package com.tarkrakov.tearsofink.weapon.ranged;

/** Shared numbers for the Ink Crossbow's server damage and equipment tooltip. */
public final class CrossbowTuning {
    public static final float DAMAGE=11f, INK_DAMAGE=15f, HEADSHOT_MULTIPLIER=2f;
    public static final double AIM_SLOW=.55, RELOAD_SLOW=.50;
    public static final int FOCUS_TICKS=12;
    public static final double FOCUS_MOVEMENT=.06;
    public static final float MOVING_SPREAD=5f, FOCUSED_SPREAD=.5f;
    /** Aim animation is separate: a quick shot is allowed, but focus needs steady feet. */
    public static float spread(int focusTicks,boolean moving){
        float focus=moving?0:Math.clamp(focusTicks,0,FOCUS_TICKS)/(float)FOCUS_TICKS;
        return MOVING_SPREAD+(FOCUSED_SPREAD-MOVING_SPREAD)*focus;
    }
    private CrossbowTuning() {}
}
