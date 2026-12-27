package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** One follower entity draws the orbiting sphere and rocks, or the flight meteor; no per-rock entities. */
public class GravityAuraEntity extends OwnedEntity {
    public static final int FLIGHT = 1;

    public GravityAuraEntity(EntityType<? extends GravityAuraEntity> type, Level level) {
        super(type, level);
    }

    public static GravityAuraEntity spawn(ServerPlayer owner, int variant) {
        GravityAuraEntity entity = new GravityAuraEntity(ModRegistry.AURA.get(), owner.level());
        entity.setup(owner, variant);
        entity.setPos(owner.getX(), owner.getY(), owner.getZ());
        owner.level().addFreshEntity(entity);
        return entity;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Entity owner = clientOwner();
            if (owner == null) return;
            setPos(owner.getX(), owner.getY(), owner.getZ());
            return;
        }
        ServerPlayer owner = owner();
        boolean expired = tickCount > 1 && !AbilityManager.isAuraActive(this);
        if (owner == null || expired) {
            discard();
            return;
        }
        setPos(owner.getX(), owner.getY(), owner.getZ());
    }
}
