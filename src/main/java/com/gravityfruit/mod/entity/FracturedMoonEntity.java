package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FracturedMoonEntity extends OwnedEntity {
    public static final int FRACTURE_TICK = 16;
    public static final int SHARD_INTERVAL = 5;
    public static final int SHARDS = 5;

    private final Map<UUID, Float> ledger = new HashMap<>();
    private Vec3 target = Vec3.ZERO;

    public FracturedMoonEntity(EntityType<? extends FracturedMoonEntity> type, Level level) {
        super(type, level);
    }

    public static void spawn(ServerPlayer owner, Vec3 target) {
        FracturedMoonEntity entity = new FracturedMoonEntity(ModRegistry.MOON.get(), owner.level());
        entity.setup(owner, 0);
        entity.target = target;
        entity.setPos(target.x, target.y + 45, target.z);
        owner.level().addFreshEntity(entity);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer owner = owner();
        if (owner == null) {
            discard();
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (tickCount == FRACTURE_TICK) {
            Combat.particles(level, ParticleTypes.EXPLOSION_EMITTER, position(), 5, 3, 0);
            Combat.sound(level, target, ModRegistry.BOOM.get(), 5.0f, 0.6f);
        }
        int sinceFracture = tickCount - FRACTURE_TICK;
        if (sinceFracture >= 0 && sinceFracture % SHARD_INTERVAL == 0) {
            int index = sinceFracture / SHARD_INTERVAL;
            if (index < SHARDS) {
                // First shard hits the centre, four more ring it; together they cover an 18 block radius.
                double angle = Math.PI / 2 * (index - 1);
                Vec3 landing = index == 0 ? target : ground(target.add(Math.cos(angle) * 8, 0, Math.sin(angle) * 8));
                Vec3 start = position().add((landing.x - target.x) * 0.4, 0, (landing.z - target.z) * 0.4);
                MeteorEntity.spawn(owner, MeteorEntity.SHARD, start, landing, 10.0f, 10.0f, ledger);
            }
        }
        if (sinceFracture > SHARD_INTERVAL * SHARDS) discard();
    }

    private Vec3 ground(Vec3 around) {
        Vec3 from = around.add(0, 12, 0);
        var hit = Combat.blockRay(this, from, around.add(0, -16, 0));
        return hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? around : hit.getLocation();
    }
}
