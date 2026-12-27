package com.gravityfruit.mod.capability;

import com.gravityfruit.mod.ability.Cooldown;
import net.minecraft.nbt.CompoundTag;

public interface IGravityData {
    boolean hasGravityFruit();
    void setGravityFruit(boolean value);
    float forceMeter();
    void setForceMeter(float value);
    int upgradeStage();
    void setUpgradeStage(int value);
    int lastFlightEndTick();
    void setLastFlightEndTick(int tick);
    boolean grantedMayfly();
    void setGrantedMayfly(boolean value);
    boolean isReady(Cooldown cooldown, long gameTime);
    void startCooldown(Cooldown cooldown, long gameTime);
    int remaining(Cooldown cooldown, long gameTime);
    void copyFrom(IGravityData other);
    CompoundTag save();
    void load(CompoundTag tag);
}
