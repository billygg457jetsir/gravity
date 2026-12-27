package com.gravityfruit.mod.ability;

/** X, black hole barrage: timing in ticks and how it weakens when held too long. */
public final class XTimeline {
    public static final int OPEN = 6;          // the hole forms before the first rock leaves
    public static final int MIN_FIRE = 12;     // a quick tap still throws a short burst
    public static final int INTERVAL = 2;      // one rock every 2 ticks
    public static final int FADE = 10;         // the hole closes; nothing is locked meanwhile
    public static final int FULL_POWER = 60;   // 3 seconds at full strength
    public static final int WEAKEN_OVER = 80;  // then drops to MIN_POWER over 4 seconds
    public static final float MIN_POWER = 0.35f;

    /** 1 while fresh, falling to MIN_POWER. Scales speed, damage, accuracy and stun. */
    public static float power(int age) {
        float over = Math.max(0, age - FULL_POWER) / (float) WEAKEN_OVER;
        return Math.max(MIN_POWER, 1 - over * (1 - MIN_POWER));
    }

    public static float speed(float power) { return 2.0f * power; }
    public static float spread(float power) { return 0.015f + (1 - power) * 0.14f; }
    public static int stunTicks(float power) { return Math.round(16 * power); }

    private XTimeline() {}
}
