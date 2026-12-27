package com.gravityfruit.mod.entity;

import net.minecraft.world.entity.Entity;
import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SingularityEntity extends OwnedEntity {
    public SingularityEntity(EntityType<? extends SingularityEntity> type, Level level) {
        super(type, level);
    }

    public static SingularityEntity spawn(ServerPlayer owner) {
        SingularityEntity entity = new SingularityEntity(ModRegistry.SINGULARITY.get(), owner.level());
        entity.setup(owner, 0);
        entity.follow(owner);
        owner.level().addFreshEntity(entity);
        Combat.sound(owner.serverLevel(), entity.position(), ModRegistry.HUM.get(), 1.5f, 0.6f);
        return entity;
    }

    /** Stays just in front of the caster's hand. */
    private void follow(Entity owner) {
        Vec3 pos = owner.getEyePosition().add(owner.getLookAngle().scale(1.8)).add(0, -0.4, 0);
        setPos(pos.x, pos.y, pos.z);
    }

    private double reach() {
        return 6.0 + Math.min(tickCount, 40) * 0.1;
    }

    public void detonate(ServerPlayer owner) {
        implode(owner);
        discard();
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            Entity holder = clientOwner();
            if (holder != null) follow(holder);
            for (int i = 0; i < 3; i++) {
                Vec3 offset = new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.5, random.nextDouble() - 0.5)
                        .normalize().scale(3.5);
                Vec3 velocity = offset.scale(-0.08);
                level().addParticle(ModRegistry.SINGULARITY_PARTICLE.get(), getX() + offset.x, getY() + offset.y,
                        getZ() + offset.z, velocity.x, velocity.y, velocity.z);
            }
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || tickCount > 80) {
            discard();
            return;
        }
        follow(owner);
        for (LivingEntity target : Combat.targets(owner, position(), reach())) {
            Vec3 pull = position().subtract(target.getBoundingBox().getCenter()).scale(0.25);
            // Capped, otherwise targets at the edge would be flung straight through the core.
            if (pull.length() > 0.5) pull = pull.normalize().scale(0.5);
            Combat.setMotion(target, pull);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 2));
        }
    }

    private void implode(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        boolean hitPlayer = false;
        boolean hitMob = false;
        for (LivingEntity target : Combat.targets(owner, position(), reach() + 1)) {
            if (Combat.hurt(owner, this, target, 11.0f, ModRegistry.GRAVITY_DAMAGE)) {
                if (target instanceof Player) hitPlayer = true;
                else hitMob = true;
            }
            Vec3 away = target.position().subtract(owner.position()).multiply(1, 0, 1).normalize();
            Combat.setMotion(target, away.scale(1.2).add(0, 0.6, 0));
        }
        if (hitPlayer || hitMob) AbilityManager.gainMeter(owner, hitPlayer ? 24.0f : 12.0f);
        Combat.particles(level, ParticleTypes.EXPLOSION_EMITTER, position(), 1, 0, 0);
        Combat.particles(level, ModRegistry.RING_PARTICLE.get(), position(), 6, 1.0, 0);
        Combat.sound(level, position(), ModRegistry.IMPACT.get(), 2.0f, 0.7f);
    }
}
