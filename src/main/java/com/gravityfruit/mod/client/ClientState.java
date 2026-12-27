package com.gravityfruit.mod.client;

import com.gravityfruit.mod.ability.Cooldown;
import com.gravityfruit.mod.network.SyncGravityDataS2CPacket;

/** Client-side mirror of the server data. Deliberately free of client-only imports. */
public final class ClientState {
    public static boolean hasFruit;
    public static boolean flying;
    public static float meter;
    public static int stage;
    public static final int[] COOLDOWNS = new int[Cooldown.values().length];
    public static float trauma;
    public static float traumaDecay;
    public static float shakeRoll;
    public static float shakeFov;
    public static int time;
    public static boolean moonNight;

    public static void apply(SyncGravityDataS2CPacket packet) {
        hasFruit = packet.hasFruit();
        meter = packet.meter();
        stage = packet.stage();
        flying = packet.flying();
        System.arraycopy(packet.cooldowns(), 0, COOLDOWNS, 0, Math.min(packet.cooldowns().length, COOLDOWNS.length));
    }

    public static void shake(float amount, float decay, float roll, float fov) {
        if (amount < trauma) return;
        trauma = Math.min(1.0f, amount);
        traumaDecay = Math.max(0.01f, decay);
        shakeRoll = roll;
        shakeFov = fov;
    }

    public static void tick() {
        for (int i = 0; i < COOLDOWNS.length; i++) {
            if (COOLDOWNS[i] > 0) COOLDOWNS[i]--;
        }
        time++;
        trauma = Math.max(0, trauma - traumaDecay);
    }

    public static void reset() {
        hasFruit = false;
        flying = false;
        meter = 0;
        stage = 0;
        trauma = 0;
        moonNight = false;
        java.util.Arrays.fill(COOLDOWNS, 0);
    }

    private ClientState() {}
}
