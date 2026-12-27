package com.gravityfruit.mod.ability;

import com.gravityfruit.mod.config.GravityConfig;

import java.util.function.IntSupplier;

public enum Cooldown {
    M1(() -> Balance.M1_COOLDOWN, "M1"),
    Z(() -> GravityConfig.Z.cooldown().get(), "Z"),
    X(() -> GravityConfig.X.cooldown().get(), "X"),
    C(() -> Balance.C_COOLDOWN, "C"),
    V(() -> GravityConfig.V.cooldown().get(), "V"),
    F_TAP(() -> Balance.F_TAP_COOLDOWN, "F"),
    F_FLY(() -> Balance.F_FLY_COOLDOWN, "Fly");

    private final IntSupplier ticks;
    public final String label;

    Cooldown(IntSupplier ticks, String label) {
        this.ticks = ticks;
        this.label = label;
    }

    public int ticks() {
        return ticks.getAsInt();
    }
}
