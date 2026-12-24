package com.gravity.client;

import java.util.HashMap;
import java.util.Map;

public final class ClientState {
    public static final class Anim {
        public final int id;
        public int age;
        Anim(int id) { this.id = id; }
        public int length() { return id < 5 ? 16 : 7; }
    }

    public static boolean hasPower, casting;
    public static float energy, maxEnergy = 100;
    public static int combo;
    public static int[] cooldown = new int[5], total = {1, 1, 1, 1, 1};
    public static final Map<Integer, Anim> anims = new HashMap<>();

    static void sync(boolean has, float e, float max, int c, int[] cd, int[] t, boolean cast) {
        hasPower = has; energy = e; maxEnergy = max; combo = c; cooldown = cd; total = t; casting = cast;
    }

    static void play(int entity, int anim) {
        anims.put(entity, new Anim(anim));
    }

    static void tick() {
        for (int i = 0; i < 5; i++) if (cooldown[i] > 0) cooldown[i]--;
        anims.values().removeIf(a -> ++a.age >= a.length());
    }

    static void reset() {
        hasPower = casting = false;
        combo = 0;
        anims.clear();
    }
}
