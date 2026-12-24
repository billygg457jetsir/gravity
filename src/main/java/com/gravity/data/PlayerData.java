package com.gravity.data;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class PlayerData extends PersistentState {
    private final Set<UUID> owners = new HashSet<>();

    private static PlayerData fromNbt(NbtCompound nbt) {
        PlayerData data = new PlayerData();
        for (String key : nbt.getCompound("owners").getKeys()) data.owners.add(UUID.fromString(key));
        return data;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt) {
        NbtCompound c = new NbtCompound();
        owners.forEach(u -> c.putBoolean(u.toString(), true));
        nbt.put("owners", c);
        return nbt;
    }

    private static PlayerData get(ServerPlayerEntity p) {
        return p.getServer().getOverworld().getPersistentStateManager()
                .getOrCreate(PlayerData::fromNbt, PlayerData::new, "gravity_players");
    }

    public static boolean has(ServerPlayerEntity p) {
        return get(p).owners.contains(p.getUuid());
    }

    public static void set(ServerPlayerEntity p, boolean value) {
        PlayerData data = get(p);
        if (value) data.owners.add(p.getUuid());
        else data.owners.remove(p.getUuid());
        data.markDirty();
    }
}
