package com.gravityfruit.mod.ability;

/**
 * Every damage and cooldown number of M1, F and the unused domes (Z, X, C, V are in GravityConfig). The reference video does not show any of them,
 * so these are temporary values: change them here. Times are in ticks (20 = 1 second).
 */
public final class Balance {
    public static final int M1_COOLDOWN = 12;
    public static final int C_COOLDOWN = 240;
    public static final int F_TAP_COOLDOWN = 10;
    public static final int F_FLY_COOLDOWN = 80;


    public static final float M1_PULL_DAMAGE = 6.0f;
    public static final float M1_SWIPE_DAMAGE = 5.0f;
    public static final float M1_METEOR_DAMAGE = 7.5f;
    public static final float C_COLLAPSE_DAMAGE = 12.0f;
    public static final float C_SINGULARITY_DAMAGE = 18.0f;
    public static final float F_FLIGHT_LAUNCH_DAMAGE = 14.0f;
    public static final float F_TAP_LAUNCH_DAMAGE = 9.0f;

    private Balance() {}
}
