package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Destruction;
import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.ability.Scheduler;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.UUID;

public class MeteorEntity extends OwnedEntity {
    public static final int MINI = 0;
    public static final int ASTEROID = 1;
    public static final int SHARD = 2;
    public static final int DECOR = 3;
    public static final int LAUNCH = 4;
    private static final float TOTAL_SHARD_CAP = 32.0f;

    private Vec3 target = Vec3.ZERO;
    private float damage;
    private float radius;
    /** Shared by all shards of one moon to cap the damage per victim. */
    private Map<UUID, Float> ledger;

    public MeteorEntity(EntityType<? extends MeteorEntity> type, Level level) {
        super(type, level);
    }

    public static float sizeOf(int variant) {
        return switch (variant) {
            case ASTEROID -> 3.0f;
            case SHARD -> 2.0f;
            case DECOR -> 0.7f;
            case LAUNCH -> 1.5f;
            default -> 0.6f;
        };
    }

    public static void spawn(ServerPlayer owner, int variant, Vec3 start, Vec3 target, float damage, float radius,
                             @Nullable Map<UUID, Float> ledger) {
        MeteorEntity entity = new MeteorEntity(ModRegistry.METEOR.get(), owner.level());
        entity.setup(owner, variant);
        entity.target = target;
        entity.damage = damage;
        entity.radius = radius;
        entity.ledger = ledger;
        double speed = variant == MINI ? 1.2 : 2.0;
        entity.setPos(start.x, start.y, start.z);
        entity.setDeltaMovement(target.subtract(start).normalize().scale(speed));
        owner.level().addFreshEntity(entity);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = getDeltaMovement();
        if (level().isClientSide) {
            float size = sizeOf(getVariant());
            // The F boulder has its own flame trail in the renderer.
            for (int i = 0; getVariant() != LAUNCH && i < (size > 1 ? 4 : 1); i++) {
                level().addParticle(ModRegistry.TRAIL_PARTICLE.get(), getX() + (random.nextDouble() - 0.5) * size,
                        getY() + (random.nextDouble() - 0.5) * size, getZ() + (random.nextDouble() - 0.5) * size, 0, 0, 0);
            }
            setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || tickCount > 200) {
            discard();
            return;
        }
        if (position().distanceTo(target) <= motion.length()) {
            setPos(target.x, target.y, target.z);
            impact(owner);
            discard();
        } else {
            setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
        }
    }

    private void impact(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        int variant = getVariant();
        BlockState ground = level.getBlockState(BlockPos.containing(target.x, target.y - 0.5, target.z));
        if (!ground.isAir()) {
            // Purely visual client particles; no falling block entities.
            Combat.particles(level, new BlockParticleOption(ParticleTypes.BLOCK, ground), target.add(0, 0.5, 0),
                    variant == ASTEROID ? 120 : 30, radius * 0.25, 0.3);
        }
        if (variant == DECOR) {
            Combat.particles(level, ModRegistry.SINGULARITY_PARTICLE.get(), target, 10, 0.5, 0.1);
            return;
        }
        for (LivingEntity victim : Combat.targets(owner, target, radius)) {
            float amount = damage;
            if (ledger != null) {
                amount = Math.min(damage, TOTAL_SHARD_CAP - ledger.getOrDefault(victim.getUUID(), 0.0f));
                if (amount <= 0) continue;
                ledger.merge(victim.getUUID(), amount, Float::sum);
            }
            Combat.hurt(owner, this, victim, amount, ModRegistry.GRAVITY_DAMAGE);
            Vec3 away = victim.position().subtract(target).multiply(1, 0, 1).normalize();
            // The asteroid drags victims into its crater; everything else knocks them away.
            double push = variant == ASTEROID ? -0.9 : variant == MINI ? 0.4 : 1.0;
            Combat.setMotion(victim, away.scale(push).add(0, 0.4, 0));
        }
        Combat.particles(level, variant == MINI ? ParticleTypes.EXPLOSION : ParticleTypes.EXPLOSION_EMITTER,
                target.add(0, 0.5, 0), variant == ASTEROID ? 4 : 1, variant == ASTEROID ? 3 : 0, 0);
        Combat.particles(level, ModRegistry.RING_PARTICLE.get(), target.add(0, 0.5, 0), variant == MINI ? 1 : 8,
                radius * 0.3, 0);
        Combat.sound(level, target, ModRegistry.IMPACT.get(), variant == MINI ? 1.0f : 4.0f, variant == MINI ? 0.8f : 0.6f);
        if (variant == MINI) return;

        Combat.shake(level, target, variant == SHARD ? 40 : 25, variant == SHARD ? 3.5f : 2.5f, 14);
        Destruction.blast(owner, position(), 3.0);
        if (variant == SHARD) {
            Vec3 scorch = target;
            float spread = radius * 0.3f;
            for (int delay = 5; delay <= 60; delay += 5) {
                Scheduler.later(delay, () -> Combat.particles(level, ModRegistry.SINGULARITY_PARTICLE.get(),
                        scorch.add(0, 0.3, 0), 10, spread, 0.01));
            }
        }
    }

    /** Only with the gravityFruitGriefing game rule: a small, hard-capped crater with no item drops. */
    private void crater(ServerPlayer owner, ServerLevel level) {
        BlockPos center = BlockPos.containing(target);
        int broken = 0;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -2, -4), center.offset(4, 1, 4))) {
            if (broken >= 80) break;
            BlockState state = level.getBlockState(pos);
            if (state.isAir() || state.hasBlockEntity() || pos.distSqr(center) > 16) continue;
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness < 0 || hardness > 10 || !level.mayInteract(owner, pos)) continue;
            level.destroyBlock(pos.immutable(), false, owner);
            broken++;
        }
    }
}
