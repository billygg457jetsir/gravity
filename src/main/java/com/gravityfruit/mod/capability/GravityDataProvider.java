package com.gravityfruit.mod.capability;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

public class GravityDataProvider implements ICapabilitySerializable<CompoundTag> {
    public static final Capability<IGravityData> CAPABILITY = CapabilityManager.get(new CapabilityToken<>() {});

    private final GravityData data = new GravityData();
    private final LazyOptional<IGravityData> optional = LazyOptional.of(() -> data);

    @Nonnull
    @Override
    public <T> LazyOptional<T> getCapability(@Nonnull Capability<T> capability, @Nullable Direction side) {
        return CAPABILITY.orEmpty(capability, optional);
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.save();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        data.load(tag);
    }

    public void invalidate() {
        optional.invalidate();
    }

    @Nullable
    public static IGravityData get(Player player) {
        return player.getCapability(CAPABILITY).resolve().orElse(null);
    }
}
