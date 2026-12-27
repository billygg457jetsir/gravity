package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Combat;
import com.gravityfruit.mod.ability.Destruction;
import com.gravityfruit.mod.ability.Stun;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** One rock thrown by the X black hole. Flies straight; the server does all hit tests. */
public class GravityShardEntity extends OwnedEntity {
    private static final int LIFE = 30;
    /** Block state id, or -1 for the purple flight boulder material. */
    private static final EntityDataAccessor<Integer> MATERIAL =
            SynchedEntityData.defineId(GravityShardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> VELOCITY =
            SynchedEntityData.defineId(GravityShardEntity.class, EntityDataSerializers.VECTOR3);
    private float damage;
    private int stun;

    public GravityShardEntity(EntityType<? extends GravityShardEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MATERIAL, -1);
        entityData.define(VELOCITY, new Vector3f());
    }

    public int material() { return entityData.get(MATERIAL); }
    public Vec3 velocity() { return new Vec3(entityData.get(VELOCITY)); }

    public static void spawn(ServerPlayer owner, Vec3 pos, Vec3 velocity, BlockState material,
                             float damage, int stun) {
        GravityShardEntity shard = new GravityShardEntity(ModRegistry.SHARD.get(), owner.level());
        shard.setup(owner, 0);
        shard.entityData.set(MATERIAL, material == null ? -1 : Block.getId(material));
        shard.entityData.set(VELOCITY, velocity.toVector3f());
        shard.damage = damage;
        shard.stun = stun;
        shard.setPos(pos.x, pos.y, pos.z);
        owner.level().addFreshEntity(shard);
    }

    @Override
    public void tick() {
        super.tick();
        Vec3 motion = velocity();
        if (level().isClientSide) {
            setPos(getX() + motion.x, getY() + motion.y, getZ() + motion.z);
            return;
        }
        ServerPlayer owner = owner();
        if (owner == null || tickCount > LIFE) {
            discard();
            return;
        }
        Vec3 from = position();
        Vec3 to = from.add(motion);
        HitResult block = Combat.blockRay(this, from, to);
        boolean blocked = block.getType() != HitResult.Type.MISS;
        if (blocked) to = block.getLocation();

        LivingEntity hit = null;
        double closest = Double.MAX_VALUE;
        for (LivingEntity target : level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1.5),
                e -> Combat.isTarget(owner, e))) {
            AABB box = target.getBoundingBox().inflate(0.4);
            if ((box.contains(from) || box.clip(from, to).isPresent()) && target.distanceToSqr(from) < closest) {
                closest = target.distanceToSqr(from);
                hit = target;
            }
        }
        if (hit != null) {
            if (Combat.hurt(owner, this, hit, damage, ModRegistry.GRAVITY_DAMAGE)) {
                Stun.apply(hit, stun);
                double push = GravityConfig.X.knockback().get() * 0.1;
                Combat.setMotion(hit, hit.getDeltaMovement().scale(0.3).add(motion.normalize().scale(push)));
            }
            burst(hit.getBoundingBox().getCenter());
        } else if (blocked) {
            burst(to);
            Destruction.blast(owner, to.add(motion.normalize().scale(0.2)), 1.1);
        } else {
            setPos(to.x, to.y, to.z);
        }
    }

    private void burst(Vec3 at) {
        BlockState state = material() < 0 ? Blocks.COBBLESTONE.defaultBlockState() : Block.stateById(material());
        Combat.particles((ServerLevel) level(), new BlockParticleOption(ParticleTypes.BLOCK, state), at, 6, 0.2, 0.1);
        discard();
    }
}
