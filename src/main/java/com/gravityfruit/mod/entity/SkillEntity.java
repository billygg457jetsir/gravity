package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Destruction;
import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.ability.XTimeline;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashSet;
import java.util.Set;

/**
 * One cast of Z or X. The server owns timing, hitboxes and damage; the client draws from the
 * same synced values. All times are ticks and are estimates read from the reference video.
 */
public class SkillEntity extends OwnedEntity {
    public static final int Z = 0;
    public static final int X = 1;
    public static final int Z_END = 50;
    private static final EntityDataAccessor<Integer> RELEASED =
            SynchedEntityData.defineId(SkillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> HELD =
            SynchedEntityData.defineId(SkillEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(SkillEntity.class, EntityDataSerializers.FLOAT);

    private static final EntityDataAccessor<Boolean> FLYING =
            SynchedEntityData.defineId(SkillEntity.class, EntityDataSerializers.BOOLEAN);

    private final Set<Integer> alreadyHit = new HashSet<>();

    public SkillEntity(EntityType<? extends SkillEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RELEASED, -1);
        entityData.define(HELD, 0);
        entityData.define(FLYING, false);
        entityData.define(RADIUS, 8.0f);
    }

    public int released() { return entityData.get(RELEASED); }
    public int held() { return entityData.get(HELD); }
    public float radius() { return entityData.get(RADIUS); }
    /** X only: cast while riding the Shooting Star, so it throws boulder material. */
    public boolean flying() { return entityData.get(FLYING); }
    public boolean charging() { return released() < 0; }

    public static GravityConfig.Move config(int variant) {
        return switch (variant) {
            case Z -> GravityConfig.Z;
            default -> GravityConfig.X;
        };
    }

    public static SkillEntity spawn(ServerPlayer owner, int variant) {
        SkillEntity skill = new SkillEntity(ModRegistry.SKILL.get(), owner.level());
        skill.setup(owner, variant);
        GravityConfig.Move move = config(variant);
        skill.entityData.set(RADIUS, move.radius().get().floatValue());
        Vec3 pos = owner.position();
        skill.setPos(pos.x, pos.y, pos.z);
        owner.level().addFreshEntity(skill);
        Combat.sound(owner.serverLevel(), owner.position(), ModRegistry.HUM.get(), 1.6f,
                0.9f);
        return skill;
    }

    /** Key released (or the charge timed out). */
    public void release(ServerPlayer owner) {
        if (!charging()) return;
        int held = tickCount;
        entityData.set(HELD, held);
        entityData.set(RELEASED, tickCount);
        ServerLevel level = owner.serverLevel();
        float power = Mth.clamp(held / 50.0f, 0, 1);
        GravityConfig.Move move = config(getVariant());
        float base = move.radius().get().floatValue();
        if (getVariant() == Z) {
            entityData.set(RADIUS, base * (0.75f + 0.35f * power));
            setPos(owner.getX(), owner.getY(), owner.getZ());
            Combat.sound(level, position(), ModRegistry.BOOM.get(), 2.0f, 0.9f);
            Combat.shake(level, position(), 24, 2.5f, 12);
        }
        AbilityManager.released(owner, this);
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
        if (getVariant() == X) {
            tickBarrage(owner);
            return;
        }
        if (charging()) {
            if (getVariant() == Z) {
                setPos(owner.getX(), owner.getY(), owner.getZ());
                // Gentle suction while the dome is held.
                pullIn(owner, radius() * Math.min(1.0f, tickCount / 16.0f), 0.3, 0.0);
                if (tickCount % 10 == 0) {
                    float dome = radius() * Math.min(1.0f, tickCount / 16.0f);
                    for (LivingEntity target : Combat.targets(owner, position().add(0, 1, 0), dome)) {
                        Combat.hurt(owner, this, target, damage(0.1f), ModRegistry.GRAVITY_DAMAGE);
                    }
                }
            }
            if (tickCount >= 80) release(owner);
            return;
        }
        int t = tickCount - released();
        tickPush(owner, t);
    }

    private float damage(float fraction) {
        return (float) (config(getVariant()).damage().get() * fraction);
    }

    /** Vertical cylinder test used by every ground area. */
    private void area(ServerPlayer owner, Vec3 center, double radius, float fraction, double outward, double up,
                      boolean once) {
        double vertical = GravityConfig.VERTICAL_RANGE.get();
        for (LivingEntity target : Combat.targets(owner, center, Math.hypot(radius, vertical))) {
            Vec3 to = target.position().subtract(center);
            if (to.horizontalDistance() > radius + target.getBbWidth() / 2 || Math.abs(to.y) > vertical) continue;
            if (once && !alreadyHit.add(target.getId())) continue;
            Combat.hurt(owner, this, target, damage(fraction), ModRegistry.GRAVITY_DAMAGE);
            Vec3 away = to.multiply(1, 0, 1).normalize().scale(outward);
            Combat.setMotion(target, away.add(0, up, 0));
        }
    }

    /** On release everything in range is dragged to the caster. Damage is dealt once. */
    private void tickPush(ServerPlayer owner, int t) {
        if (t == 1) {
            area(owner, owner.position(), radius(), 1.0f, 0.0, 0.0, true);
            Destruction.sweep(owner, owner.position(), radius() * 0.6);
        }
        if (t >= 1 && t <= 14) pullIn(owner, radius(), config(Z).knockback().get(), 0.08);
        if (t > Z_END) discard();
    }

    /** Pulls toward a spot right in front of the caster, slowing down on arrival so nothing overshoots. */
    private void pullIn(ServerPlayer owner, double radius, double strength, double lift) {
        double vertical = GravityConfig.VERTICAL_RANGE.get();
        Vec3 center = owner.position();
        for (LivingEntity target : Combat.targets(owner, center, Math.hypot(radius, vertical))) {
            Vec3 to = center.subtract(target.position());
            double distance = to.horizontalDistance();
            if (distance > radius + target.getBbWidth() / 2 || Math.abs(to.y) > vertical) continue;
            double speed = Math.max(0, Math.min(strength, (distance - 1.8) * 0.35));
            Vec3 toward = to.multiply(1, 0, 1).normalize().scale(speed);
            Combat.setMotion(target, toward.add(0, distance > 1.8 ? lift : 0, 0));
        }
    }

    /** Black hole above the head: throws rocks at the crosshair for as long as X is held. */
    private void tickBarrage(ServerPlayer owner) {
        setPos(owner.getX(), owner.getY(), owner.getZ());
        entityData.set(FLYING, AbilityManager.isFlying(owner));
        int end = charging() ? Integer.MAX_VALUE : Math.max(released(), XTimeline.MIN_FIRE);
        if (tickCount > end && tickCount - end >= XTimeline.FADE) {
            discard();
            return;
        }
        if (tickCount > end || tickCount < XTimeline.OPEN || tickCount % XTimeline.INTERVAL != 0) return;

        float power = XTimeline.power(tickCount);
        Vec3 hole = owner.position().add(0, owner.getBbHeight() + 1.1, 0);
        // Under a low ceiling the rocks start below it.
        HitResult ceiling = Combat.blockRay(owner, owner.getEyePosition(), hole);
        if (ceiling.getType() != HitResult.Type.MISS) hole = owner.getEyePosition();
        Vec3 aim = Combat.aimPoint(owner, Math.max(48.0, config(X).range().get()));
        float spread = XTimeline.spread(power);
        Vec3 direction = aim.subtract(hole).normalize().add(random.nextGaussian() * spread,
                random.nextGaussian() * spread, random.nextGaussian() * spread).normalize();
        GravityShardEntity.spawn(owner, hole.add(direction.scale(0.6)), direction.scale(XTimeline.speed(power)),
                flying() ? null : material(owner), damage(0.1f * power), XTimeline.stunTicks(power));
        if (tickCount % 6 == 0) {
            Combat.sound(owner.serverLevel(), hole, ModRegistry.LAUNCH.get(), 0.6f, 0.6f + power * 0.7f);
        }
    }

    /** A random full block from the ground around the caster; the floor far below when in the air. */
    private BlockState material(ServerPlayer owner) {
        BlockPos feet = owner.blockPosition();
        for (int i = 0; i < 12; i++) {
            BlockState state = level().getBlockState(feet.offset(random.nextInt(7) - 3, -1 - random.nextInt(2),
                    random.nextInt(7) - 3));
            if (usable(state)) return state;
        }
        for (int down = 1; down <= 32; down++) {
            BlockState state = level().getBlockState(feet.below(down));
            if (usable(state)) return state;
        }
        return Blocks.STONE.defaultBlockState();
    }

    private static boolean usable(BlockState state) {
        return !state.isAir() && !state.hasBlockEntity() && state.getFluidState().isEmpty()
                && state.getRenderShape() == RenderShape.MODEL;
    }
}
