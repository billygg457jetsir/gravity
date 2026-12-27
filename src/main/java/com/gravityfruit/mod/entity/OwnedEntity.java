package com.gravityfruit.mod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;

import javax.annotation.Nullable;
import java.util.UUID;

/** Short-lived, unsaved ability entity that belongs to a player. */
public abstract class OwnedEntity extends Entity {
    private static final EntityDataAccessor<Integer> OWNER_ID = SynchedEntityData.defineId(OwnedEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> VARIANT = SynchedEntityData.defineId(OwnedEntity.class, EntityDataSerializers.INT);
    private UUID ownerUuid;

    protected OwnedEntity(EntityType<?> type, Level level) {
        super(type, level);
        noPhysics = true;
        noCulling = true;
    }

    protected void setup(ServerPlayer owner, int variant) {
        ownerUuid = owner.getUUID();
        entityData.set(OWNER_ID, owner.getId());
        entityData.set(VARIANT, variant);
    }

    public int getVariant() {
        return entityData.get(VARIANT);
    }

    @Nullable
    public Entity clientOwner() {
        return level().getEntity(entityData.get(OWNER_ID));
    }

    /** Server side: the owner, only while online, alive and in the same dimension. */
    @Nullable
    protected ServerPlayer owner() {
        if (ownerUuid == null || level().getServer() == null) return null;
        ServerPlayer player = level().getServer().getPlayerList().getPlayer(ownerUuid);
        return player != null && player.isAlive() && player.level() == level() ? player : null;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(OWNER_ID, -1);
        entityData.define(VARIANT, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 192.0 * 192.0;
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
