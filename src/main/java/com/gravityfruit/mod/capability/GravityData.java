package com.gravityfruit.mod.capability;

import com.gravityfruit.mod.ability.Cooldown;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;

public class GravityData implements IGravityData {
    private static final int NEVER = -100000;
    private boolean hasFruit;
    private boolean grantedMayfly;
    private float meter;
    private int stage = 3;
    private int lastFlightEndTick = NEVER;
    private final long[] cooldownEnd = new long[Cooldown.values().length];

    @Override public boolean hasGravityFruit() { return hasFruit; }
    @Override public void setGravityFruit(boolean value) { hasFruit = value; }
    @Override public float forceMeter() { return meter; }
    @Override public void setForceMeter(float value) { meter = Mth.clamp(value, 0.0f, 100.0f); }
    @Override public int upgradeStage() { return stage; }
    @Override public void setUpgradeStage(int value) { stage = Mth.clamp(value, 0, 3); }
    @Override public int lastFlightEndTick() { return lastFlightEndTick; }
    @Override public void setLastFlightEndTick(int tick) { lastFlightEndTick = tick; }
    @Override public boolean grantedMayfly() { return grantedMayfly; }
    @Override public void setGrantedMayfly(boolean value) { grantedMayfly = value; }

    @Override
    public boolean isReady(Cooldown cooldown, long gameTime) {
        return remaining(cooldown, gameTime) <= 0;
    }

    @Override
    public void startCooldown(Cooldown cooldown, long gameTime) {
        cooldownEnd[cooldown.ordinal()] = gameTime + cooldown.ticks();
    }

    @Override
    public int remaining(Cooldown cooldown, long gameTime) {
        // Clamped so that moving a player to a world with a younger clock can never lock a move.
        return (int) Mth.clamp(cooldownEnd[cooldown.ordinal()] - gameTime, 0L, cooldown.ticks());
    }

    @Override
    public void copyFrom(IGravityData other) {
        load(other.save());
    }

    @Override
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("hasFruit", hasFruit);
        tag.putBoolean("grantedMayfly", grantedMayfly);
        tag.putFloat("meter", meter);
        tag.putInt("stage", stage);
        tag.putInt("flightEnd", lastFlightEndTick);
        tag.putLongArray("cooldowns", cooldownEnd.clone());
        return tag;
    }

    @Override
    public void load(CompoundTag tag) {
        hasFruit = tag.getBoolean("hasFruit");
        grantedMayfly = tag.getBoolean("grantedMayfly");
        meter = tag.getFloat("meter");
        stage = tag.contains("stage") ? Mth.clamp(tag.getInt("stage"), 0, 3) : 3;
        lastFlightEndTick = tag.contains("flightEnd") ? tag.getInt("flightEnd") : NEVER;
        long[] saved = tag.getLongArray("cooldowns");
        System.arraycopy(saved, 0, cooldownEnd, 0, Math.min(saved.length, cooldownEnd.length));
    }
}
