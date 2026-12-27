package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Destruction;
import com.gravityfruit.mod.ability.Balance;
import com.gravityfruit.mod.ability.CTimeline;
import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The C move. TAP flies along the ground and tears it up; HELD builds a meteor and drops it. */
public class VortexEntity extends OwnedEntity {
    public static final int TAP = 0;
    public static final int HELD = 1;
    private static final float SKY = 11.0f;
    /** Height of the entity above the floor it will hit. */
    private static final EntityDataAccessor<Float> HEIGHT =
            SynchedEntityData.defineId(VortexEntity.class, EntityDataSerializers.FLOAT);
    private Vec3 start = Vec3.ZERO;
    private Vec3 end = Vec3.ZERO;

    public VortexEntity(EntityType<? extends VortexEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(HEIGHT, 3.0f);
    }

    public float height() {
        return entityData.get(HEIGHT);
    }

    public static void spawn(ServerPlayer owner, int variant) {
        VortexEntity entity = new VortexEntity(ModRegistry.VORTEX.get(), owner.level());
        entity.setup(owner, variant);
        if (variant == TAP) {
            Vec3 forward = Vec3.directionFromRotation(0, owner.getYRot());
            Vec3 from = owner.position().add(0, 3.0, 0);
            Vec3 to = from.add(forward.scale(22));
            // Stop in front of walls.
            to = Combat.blockRay(owner, from, to).getLocation().subtract(forward.scale(0.5));
            entity.start = from;
            entity.end = to;
            entity.setPos(from.x, from.y, from.z);
        } else {
            Vec3 aim = Combat.aimPoint(owner, 40);
            Vec3 floor = Combat.blockRay(owner, aim.add(0, 0.5, 0), aim.add(0, -32, 0)).getLocation();
            entity.end = floor;
            entity.start = floor.add(0, SKY, 0);
            entity.setPos(owner.getX(), owner.getY(), owner.getZ());
        }
        owner.level().addFreshEntity(entity);
        Combat.sound(owner.serverLevel(), owner.position(), ModRegistry.HUM.get(), 2.0f, 0.6f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer owner = owner();
        if (owner == null || tickCount > (getVariant() == TAP ? CTimeline.TAP_END : CTimeline.END)) {
            discard();
            return;
        }
        if (getVariant() == TAP) tickTap(owner);
        else tickHeld(owner);
    }

    private void tickTap(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (tickCount >= CTimeline.TAP_FLY && tickCount < CTimeline.TAP_IMPACT) {
            double t = (tickCount - CTimeline.TAP_FLY) / (double) (CTimeline.TAP_IMPACT - CTimeline.TAP_FLY);
            Vec3 pos = start.lerp(end, t * t * (3 - 2 * t));
            setPos(pos.x, pos.y, pos.z);
            // The flying vortex tears away whatever stands in its path.
            if (tickCount % 4 == 0) Destruction.blast(owner, pos.add(0, -1.5, 0), 2.0);
            for (LivingEntity target : Combat.targets(owner, pos.add(0, -1.5, 0), 5)) {
                Vec3 pull = pos.subtract(0, 1.5, 0).subtract(target.position()).scale(0.25);
                Combat.setMotion(target, pull.length() > 1 ? pull.normalize() : pull);
                if (tickCount % 8 == 0) {
                    Combat.hurt(owner, this, target, Balance.C_COLLAPSE_DAMAGE * 0.15f, ModRegistry.GRAVITY_DAMAGE);
                }
            }
        }
        if (tickCount == CTimeline.TAP_IMPACT) {
            Vec3 floor = Combat.blockRay(owner, position(), position().add(0, -16, 0)).getLocation();
            setPos(floor.x, floor.y + 0.05, floor.z);
            blast(owner, floor, 8, Balance.C_COLLAPSE_DAMAGE);
            Destruction.blast(owner, floor, 5.0);
            Combat.shake(level, floor, 28, 2.5f, 14);
        }
    }

    private void tickHeld(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (tickCount < CTimeline.BURST) {
            setPos(owner.getX(), owner.getY(), owner.getZ());
            return;
        }
        if (tickCount == CTimeline.BURST) {
            entityData.set(HEIGHT, SKY);
            setPos(start.x, start.y, start.z);
            Combat.sound(level, start, ModRegistry.BOOM.get(), 3.0f, 0.8f);
        }
        if (tickCount > CTimeline.DIVE && tickCount <= CTimeline.IMPACT) {
            double t = (tickCount - CTimeline.DIVE) / (double) (CTimeline.IMPACT - CTimeline.DIVE);
            Vec3 pos = start.lerp(end, t * t);
            entityData.set(HEIGHT, (float) (pos.y - end.y));
            setPos(pos.x, pos.y, pos.z);
        }
        if (tickCount == CTimeline.IMPACT) {
            blast(owner, end, 11, Balance.C_SINGULARITY_DAMAGE);
            Destruction.blast(owner, end, 7.0);
            Combat.shake(level, end, 40, 3.5f, 24);
            Combat.sound(level, end, ModRegistry.BOOM.get(), 4.0f, 0.5f);
        }
    }

    private void blast(ServerPlayer owner, Vec3 center, double radius, float damage) {
        for (LivingEntity target : Combat.targets(owner, center, radius)) {
            Combat.hurt(owner, this, target, damage, ModRegistry.GRAVITY_DAMAGE);
            Vec3 away = target.position().subtract(center).multiply(1, 0, 1).normalize();
            Combat.setMotion(target, away.scale(0.9).add(0, 0.8, 0));
        }
        Combat.sound((ServerLevel) level(), center, ModRegistry.IMPACT.get(), 4.0f, 0.6f);
    }
}
