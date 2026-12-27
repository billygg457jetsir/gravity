package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Destruction;
import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.Balance;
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
import org.joml.Vector3f;

/** M1 as in the video. The entity sits on the target; START is the caster's hand relative to it. */
public class M1Entity extends OwnedEntity {
    public static final int SLAM = 0;    // star on the target, then a black crater
    public static final int LINE = 1;    // arrow beam, then a torn trench
    public static final int METEOR = 2;  // beam into the sky, then burning meteors
    private static final EntityDataAccessor<Vector3f> START =
            SynchedEntityData.defineId(M1Entity.class, EntityDataSerializers.VECTOR3);

    public M1Entity(EntityType<? extends M1Entity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(START, new Vector3f());
    }

    public Vec3 start() {
        return new Vec3(entityData.get(START));
    }

    public static int hitTick(int variant) {
        return variant == SLAM ? 24 : variant == LINE ? 16 : 34;
    }

    public static int life(int variant) {
        return hitTick(variant) + 50;
    }

    public static void spawn(ServerPlayer owner, int variant) {
        M1Entity entity = new M1Entity(ModRegistry.M1.get(), owner.level());
        entity.setup(owner, variant);
        Vec3 aim = Combat.aimPoint(owner, variant == LINE ? 16 : 40);
        Vec3 floor = Combat.blockRay(owner, aim.add(0, 0.5, 0), aim.add(0, -24, 0)).getLocation();
        entity.setPos(floor.x, floor.y + 0.05, floor.z);
        Vec3 hand = owner.position().add(0, 1.2, 0).add(Vec3.directionFromRotation(0, owner.getYRot()).scale(0.8));
        entity.entityData.set(START, hand.subtract(entity.position()).toVector3f());
        owner.level().addFreshEntity(entity);
        Combat.sound(owner.serverLevel(), hand, ModRegistry.HUM.get(), 0.8f, 1.3f);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        ServerPlayer owner = owner();
        if (owner == null || tickCount > life(getVariant())) {
            discard();
            return;
        }
        if (tickCount == hitTick(getVariant())) hit(owner);
    }

    private void hit(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        int variant = getVariant();
        boolean any = false;
        if (variant == LINE) {
            // Everything along the segment from the hand to the target, once each.
            Vec3 from = position().add(start()).add(0, -1, 0);
            Vec3 line = position().subtract(from);
            for (LivingEntity target : Combat.targets(owner, from.add(line.scale(0.5)), line.length() / 2 + 2)) {
                double t = Math.max(0, Math.min(1, target.position().subtract(from).dot(line) / Math.max(0.01, line.lengthSqr())));
                Vec3 away = target.position().subtract(from.add(line.scale(t)));
                if (away.horizontalDistance() > 1.8 + target.getBbWidth() / 2) continue;
                any |= Combat.hurt(owner, this, target, Balance.M1_SWIPE_DAMAGE, ModRegistry.GRAVITY_DAMAGE);
                Combat.setMotion(target, away.multiply(1, 0, 1).normalize().scale(0.9).add(0, 0.5, 0));
            }
        } else {
            double radius = variant == SLAM ? 4.0 : 5.5;
            float damage = variant == SLAM ? Balance.M1_PULL_DAMAGE : Balance.M1_METEOR_DAMAGE;
            for (LivingEntity target : Combat.targets(owner, position().add(0, 1, 0), radius)) {
                any |= Combat.hurt(owner, this, target, damage, ModRegistry.GRAVITY_DAMAGE);
                Vec3 to = position().subtract(target.position()).multiply(1, 0, 1);
                // The slam drags inward and down, the meteors blow outward.
                Combat.setMotion(target, variant == SLAM ? to.scale(0.2).add(0, -0.6, 0)
                        : to.normalize().scale(-0.9).add(0, 0.6, 0));
                if (variant == METEOR) target.setSecondsOnFire(3);
            }
        }
        if (variant == LINE) {
            Vec3 from = position().add(start().x, 0, start().z);
            for (int i = 2; i <= 6; i++) Destruction.blast(owner, from.lerp(position(), i / 6.0), 1.6);
        } else {
            Destruction.blast(owner, position(), variant == SLAM ? 2.5 : 4.0);
        }
        if (any) AbilityManager.gainMeter(owner, 4.0f);
        Combat.shake(level, position(), 20, variant == METEOR ? 2.2f : 1.4f, 10);
        Combat.sound(level, position(), ModRegistry.IMPACT.get(), 2.0f, variant == METEOR ? 0.7f : 1.0f);
    }
}
