package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Orbital Chain boulder, or a homing Shooting Star shard. */
public class OrbitalBoulderEntity extends OwnedEntity {
    public static final int BOULDER = 0;
    public static final int SHARD = 1;
    private float damage;

    public OrbitalBoulderEntity(EntityType<? extends OrbitalBoulderEntity> type, Level level) {
        super(type, level);
    }

    public static OrbitalBoulderEntity spawn(ServerPlayer owner, int variant, Vec3 pos, Vec3 velocity, float damage) {
        OrbitalBoulderEntity entity = new OrbitalBoulderEntity(ModRegistry.BOULDER.get(), owner.level());
        entity.setup(owner, variant);
        entity.damage = damage;
        entity.setPos(pos.x, pos.y, pos.z);
        entity.setDeltaMovement(velocity);
        owner.level().addFreshEntity(entity);
        return entity;
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide) {
            level().addParticle(ModRegistry.TRAIL_PARTICLE.get(), getX(), getY() + 0.3, getZ(), 0, 0, 0);
            setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || tickCount > 30) {
            discard();
            return;
        }
        if (getVariant() == SHARD) motion = home(owner, motion);

        Vec3 from = position();
        Vec3 to = from.add(motion);
        HitResult block = Combat.blockRay(this, from, to);
        if (block.getType() != HitResult.Type.MISS) to = block.getLocation();

        LivingEntity hit = null;
        double closest = Double.MAX_VALUE;
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.5),
                e -> Combat.isTarget(owner, e))) {
            AABB box = target.getBoundingBox().inflate(0.5);
            if ((box.contains(from) || box.clip(from, to).isPresent()) && target.distanceToSqr(from) < closest) {
                closest = target.distanceToSqr(from);
                hit = target;
            }
        }
        if (hit != null) {
            if (Combat.hurt(owner, this, hit, damage, ModRegistry.GRAVITY_DAMAGE) && getVariant() == BOULDER) {
                AbilityManager.gainMeter(owner, 3.0f);
            }
            Combat.setMotion(hit, hit.getDeltaMovement().add(motion.normalize().scale(0.25)));
            burst();
        } else if (block.getType() != HitResult.Type.MISS) {
            burst();
        } else {
            setPos(to.x, to.y, to.z);
        }
    }

    private Vec3 home(ServerPlayer owner, Vec3 motion) {
        LivingEntity best = null;
        double bestDistance = 12.0 * 12.0;
        for (LivingEntity target : Combat.targets(owner, position(), 12)) {
            double distance = target.distanceToSqr(this);
            Vec3 to = target.getBoundingBox().getCenter().subtract(position());
            if (distance < bestDistance && to.dot(motion) > 0) {
                best = target;
                bestDistance = distance;
            }
        }
        if (best == null) return motion;
        double speed = motion.length();
        Vec3 desired = best.getBoundingBox().getCenter().subtract(position()).normalize().scale(speed);
        Vec3 steered = motion.scale(0.75).add(desired.scale(0.25)).normalize().scale(speed);
        setDeltaMovement(steered);
        hasImpulse = true;
        return steered;
    }

    private void burst() {
        Combat.particles((ServerLevel) level(), ModRegistry.SINGULARITY_PARTICLE.get(), position(), 8, 0.3, 0.1);
        discard();
    }
}
