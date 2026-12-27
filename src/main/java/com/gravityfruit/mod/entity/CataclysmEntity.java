package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Destruction;
import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.ability.VTimeline;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * The V move. Release early: Form 1, a steered meteor. Hold until charged: Form 2, the cinematic.
 * The server owns the flight, the timing and the damage; clients only draw and move their camera.
 * METEOR and TARGET are stored relative to this entity, which stays where the attack began.
 */
public class CataclysmEntity extends OwnedEntity {
    public static final int CHARGING = 0;
    public static final int EMERGING = 1;
    public static final int STEERING = 2;
    public static final int DIVING = 3;
    public static final int EXPLODING = 4;
    public static final int CINEMATIC = 5;

    public static final int EMERGE_TICKS = 24;
    public static final int EXPLODE_TICKS = 90;
    private static final double ALTITUDE = 18;

    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> PHASE_START = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DURATION = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> METEOR = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> TARGET = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Float> SIZE = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> RADIUS = SynchedEntityData.defineId(CataclysmEntity.class, EntityDataSerializers.FLOAT);

    private Vec3 velocity = Vec3.ZERO;
    /** Client only: last two synced meteor positions, and the trail behind it. */
    public Vec3 previousMeteor;
    public Vec3 currentMeteor;
    public final java.util.ArrayDeque<Vec3> trail = new java.util.ArrayDeque<>();

    public CataclysmEntity(EntityType<? extends CataclysmEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(PHASE, CHARGING);
        entityData.define(PHASE_START, 0);
        entityData.define(DURATION, 220);
        entityData.define(METEOR, new Vector3f());
        entityData.define(TARGET, new Vector3f());
        entityData.define(SIZE, 3.0f);
        entityData.define(RADIUS, 9.0f);
    }

    public int phase() { return entityData.get(PHASE); }
    public float phaseAge(float partialTick) { return Math.max(0, tickCount + partialTick - entityData.get(PHASE_START)); }
    public int duration() { return entityData.get(DURATION); }
    public int impactTick() { return VTimeline.IMPACT; }
    public float size() { return entityData.get(SIZE); }
    public float radius() { return entityData.get(RADIUS); }
    public Vec3 meteorOffset() { return new Vec3(entityData.get(METEOR)); }
    public Vec3 targetOffset() { return new Vec3(entityData.get(TARGET)); }
    public Vec3 target() { return position().add(targetOffset()); }

    /** True from the moment the ultimate starts until it ends, including its own explosion. */
    public boolean cinematic() { return phase() == CINEMATIC; }

    /** Horizontal direction from the caster to the target; every camera shot is built on it. */
    public Vec3 forward() {
        Vec3 flat = targetOffset().multiply(1, 0, 1);
        return flat.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : flat.normalize();
    }

    /** Centre of the "space" shots, high above the caster, relative to this entity. */
    public static final Vec3 SPACE = new Vec3(0, 70, 0);

    public static CataclysmEntity spawn(ServerPlayer owner) {
        CataclysmEntity attack = new CataclysmEntity(ModRegistry.CATACLYSM.get(), owner.level());
        attack.setup(owner, 0);
        attack.setPos(owner.getX(), owner.getY(), owner.getZ());
        attack.updateTarget(owner);
        owner.level().addFreshEntity(attack);
        Combat.sound(owner.serverLevel(), owner.position(), ModRegistry.HUM.get(), 2.0f, 0.5f);
        return attack;
    }

    private void setPhase(int phase) {
        entityData.set(PHASE, phase);
        entityData.set(PHASE_START, tickCount);
    }

    /** V released before the charge completed: Form 1. */
    public void releaseKey(ServerPlayer owner) {
        if (phase() != CHARGING) return;
        float size = GravityConfig.METEOR_SIZE.get().floatValue();
        entityData.set(SIZE, size);
        entityData.set(RADIUS, GravityConfig.V.radius().get().floatValue());
        Vec3 start = owner.position().add(0, ALTITUDE, 0);
        BlockHitResult ceiling = Combat.blockRay(owner, owner.getEyePosition(), start);
        if (ceiling.getType() != HitResult.Type.MISS) start = ceiling.getLocation().add(0, -1, 0);
        entityData.set(METEOR, start.subtract(position()).toVector3f());
        setPhase(EMERGING);
        AbilityManager.cooldownV(owner);
        Combat.sound(owner.serverLevel(), start, ModRegistry.BOOM.get(), 3.0f, 0.6f);
    }

    /** V pressed again while steering. */
    public void confirm() {
        if (phase() != STEERING) return;
        setPhase(DIVING);
        Combat.sound((ServerLevel) level(), position().add(meteorOffset()), ModRegistry.LAUNCH.get(), 4.0f, 0.6f);
    }

    private void startCinematic(ServerPlayer owner) {
        entityData.set(SIZE, GravityConfig.CELESTIAL_SIZE.get().floatValue());
        entityData.set(RADIUS, GravityConfig.ULT_RADIUS.get().floatValue());
        entityData.set(DURATION, VTimeline.END);
        setPhase(CINEMATIC);
        AbilityManager.lockForCinematic(owner);
        AbilityManager.cooldownV(owner);
        Combat.sound(owner.serverLevel(), owner.position(), ModRegistry.BOOM.get(), 4.0f, 0.4f);
    }

    private void updateTarget(ServerPlayer owner) {
        double range = GravityConfig.V.range().get();
        Vec3 aim = Combat.aimPoint(owner, range);
        Vec3 flat = aim.subtract(position()).multiply(1, 0, 1);
        if (flat.length() > range) aim = position().add(flat.normalize().scale(range)).add(0, aim.y - getY(), 0);
        BlockHitResult down = Combat.blockRay(owner, aim.add(0, 0.5, 0), aim.add(0, -48, 0));
        Vec3 ground = down.getType() == HitResult.Type.MISS ? new Vec3(aim.x, getY(), aim.z) : down.getLocation();
        entityData.set(TARGET, ground.subtract(position()).toVector3f());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            clientTick();
            return;
        }
        ServerPlayer owner = owner();
        // Death, logout, dimension change: the entity goes, and every client camera returns with it.
        if (owner == null) {
            discard();
            return;
        }
        int t = tickCount - entityData.get(PHASE_START);
        switch (phase()) {
            case CHARGING -> {
                updateTarget(owner);
                if (owner.isShiftKeyDown()) {
                    discard();
                } else if (tickCount >= GravityConfig.CHARGE_TICKS.get() && owner.onGround()) {
                    // On the ground only: a camera takeover in mid air would leave the player floating.
                    startCinematic(owner);
                }
            }
            case EMERGING -> {
                updateTarget(owner);
                if (t >= EMERGE_TICKS) setPhase(STEERING);
            }
            case STEERING -> {
                updateTarget(owner);
                steer();
                if (t >= GravityConfig.CONTROL_TICKS.get()) confirm();
            }
            case DIVING -> dive(owner, t);
            case EXPLODING -> {
                if (t >= EXPLODE_TICKS) discard();
            }
            case CINEMATIC -> {
                if (t == impactTick()) {
                    strike(owner, target(), radius(), GravityConfig.ULT_DAMAGE.get().floatValue(),
                            GravityConfig.ULT_KNOCKBACK.get());
                    blast(96, 3.5f);
                    crater(owner, 10);
                }
                if (t >= duration()) {
                    AbilityManager.cooldownV(owner);
                    discard();
                }
            }
            default -> discard();
        }
    }

    private void steer() {
        double speed = GravityConfig.METEOR_SPEED.get();
        Vec3 meteor = meteorOffset();
        Vec3 goal = targetOffset().add(0, ALTITUDE, 0);
        Vec3 to = goal.subtract(meteor);
        Vec3 desired = to.lengthSqr() < 0.01 ? Vec3.ZERO : to.normalize().scale(Math.min(speed, to.length() * 0.2));
        velocity = velocity.lerp(desired, GravityConfig.STEERING.get());
        Vec3 next = meteor.add(velocity);
        double limit = GravityConfig.STEERING_RANGE.get();
        if (next.length() > limit) next = next.normalize().scale(limit);
        entityData.set(METEOR, next.toVector3f());
    }

    private void dive(ServerPlayer owner, int t) {
        double speed = GravityConfig.METEOR_SPEED.get() * 2.2;
        Vec3 meteor = meteorOffset();
        Vec3 to = targetOffset().subtract(meteor);
        Vec3 desired = to.normalize().scale(speed * Math.min(1.0, 0.4 + t / 15.0));
        velocity = velocity.lerp(desired, Math.min(1.0, 0.25 + t / 20.0));
        Vec3 next = meteor.add(velocity);
        Vec3 from = position().add(meteor);
        BlockHitResult wall = Combat.blockRay(this, from, position().add(next));
        boolean blocked = wall.getType() != HitResult.Type.MISS;
        if (blocked || to.length() <= velocity.length() + 0.5 || t > 100) {
            Vec3 at = blocked ? wall.getLocation() : position().add(t > 100 ? next : targetOffset());
            entityData.set(TARGET, at.subtract(position()).toVector3f());
            entityData.set(METEOR, at.subtract(position()).toVector3f());
            setPhase(EXPLODING);
            strike(owner, at, radius(), GravityConfig.V.damage().get().floatValue(), GravityConfig.V.knockback().get());
            blast(48, 3.0f);
            crater(owner, 6);
            return;
        }
        entityData.set(METEOR, next.toVector3f());
    }

    /** One hit per target: this runs exactly once for each attack. */
    private void strike(ServerPlayer owner, Vec3 center, double radius, float damage, double knockback) {
        double vertical = GravityConfig.VERTICAL_RANGE.get();
        for (LivingEntity target : Combat.targets(owner, center, Math.hypot(radius, vertical))) {
            Vec3 to = target.position().subtract(center);
            if (to.horizontalDistance() > radius + target.getBbWidth() / 2 || Math.abs(to.y) > vertical) continue;
            Combat.hurt(owner, this, target, damage, ModRegistry.DARK_MATTER_DAMAGE);
            Vec3 away = to.multiply(1, 0, 1).normalize().scale(knockback);
            Combat.setMotion(target, away.add(0, 0.9, 0));
            target.setSecondsOnFire(3);
        }
    }

    private void blast(double reach, float shake) {
        ServerLevel level = (ServerLevel) level();
        Vec3 at = target();
        Combat.sound(level, at, ModRegistry.IMPACT.get(), 8.0f, 0.5f);
        Combat.sound(level, at, ModRegistry.BOOM.get(), 6.0f, 0.5f);
        Combat.shake(level, at, reach, shake, 40);
    }

    private void crater(ServerPlayer owner, int size) {
        Destruction.blast(owner, target(), size);
    }

    private void clientTick() {
        previousMeteor = currentMeteor == null ? meteorOffset() : currentMeteor;
        currentMeteor = meteorOffset();
        if (phase() == STEERING || phase() == DIVING) {
            trail.addFirst(currentMeteor);
            while (trail.size() > 28) trail.removeLast();
        } else {
            trail.pollLast();
        }
    }
}
