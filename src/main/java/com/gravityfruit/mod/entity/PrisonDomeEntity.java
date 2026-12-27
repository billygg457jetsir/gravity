package com.gravityfruit.mod.entity;

import com.gravityfruit.mod.ability.Balance;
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

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PrisonDomeEntity extends OwnedEntity {
    public static final int STANDARD = 0;
    public static final int AWAKENED = 1;
    public static final int ORB = 2;
    private Vec3 heading = Vec3.ZERO;
    private Vec3 origin = Vec3.ZERO;

    /** Captured victims and the spot where each was caught. */
    private final Map<UUID, Vec3> captured = new HashMap<>();
    private boolean meterGiven;

    public PrisonDomeEntity(EntityType<? extends PrisonDomeEntity> type, Level level) {
        super(type, level);
    }

    public static float radiusOf(int variant) {
        return variant == AWAKENED ? 14.0f : variant == ORB ? 2.0f : 11.0f;
    }

    public static void spawn(ServerPlayer owner, Vec3 pos, boolean awakened) {
        PrisonDomeEntity entity = new PrisonDomeEntity(ModRegistry.DOME.get(), owner.level());
        entity.setup(owner, awakened ? AWAKENED : ORB);
        Vec3 start = awakened ? pos : owner.getEyePosition();
        entity.origin = start;
        entity.heading = pos.subtract(start).scale(1.0 / 20);
        entity.setPos(start.x, start.y, start.z);
        owner.level().addFreshEntity(entity);
        Combat.sound(owner.serverLevel(), pos, ModRegistry.HUM.get(), 3.0f, 0.6f);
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
        if (getVariant() == AWAKENED) tickAwakened(owner);
        else if (getVariant() == ORB) tickOrb(owner);
        else tickStandard(owner);
    }

    /** Tap form: travels to the aim point dragging whatever it meets, then implodes. */
    private void tickOrb(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        if (tickCount <= 20) setPos(getX() + heading.x, getY() + heading.y, getZ() + heading.z);
        Combat.particles(level, ModRegistry.SINGULARITY_PARTICLE.get(), position(), 8, 1.0, 0.02);
        for (LivingEntity target : Combat.targets(owner, position(), 4.5)) {
            Vec3 pull = position().subtract(target.getBoundingBox().getCenter()).scale(0.3).add(heading);
            Combat.setMotion(target, pull.length() > 1.2 ? pull.normalize().scale(1.2) : pull);
        }
        if (tickCount < 30) return;
        boolean hit = false;
        for (LivingEntity target : Combat.targets(owner, position(), 6)) {
            hit |= Combat.hurt(owner, this, target, Balance.C_COLLAPSE_DAMAGE, ModRegistry.GRAVITY_DAMAGE);
        }
        if (hit) AbilityManager.gainMeter(owner, 18.0f);
        Combat.particles(level, ParticleTypes.EXPLOSION_EMITTER, position(), 1, 0, 0);
        Combat.sound(level, position(), ModRegistry.IMPACT.get(), 2.0f, 0.8f);
        Combat.shake(level, position(), 20, 2.0f, 10);
        discard();
    }

    private void capture(ServerPlayer owner, float radius) {
        for (LivingEntity target : Combat.targets(owner, position(), radius)) {
            if (target.getY() >= getY() - 3) captured.putIfAbsent(target.getUUID(), target.position());
        }
    }

    private void tickStandard(ServerPlayer owner) {
        float radius = radiusOf(STANDARD);
        capture(owner, radius);
        boolean hitPlayer = false;
        boolean hitMob = false;
        for (UUID id : captured.keySet()) {
            if (!(((ServerLevel) level()).getEntity(id) instanceof LivingEntity target) || !target.isAlive()) continue;
            Vec3 offset = target.position().subtract(position());
            if (offset.length() > radius - 0.75) {
                Vec3 inside = position().add(offset.normalize().scale(radius - 1.25));
                target.teleportTo(inside.x, inside.y, inside.z);
                Combat.setMotion(target, offset.normalize().scale(-0.4));
            }
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 3));
            if (tickCount % 5 == 0) Combat.setMotion(target, target.getDeltaMovement().add(0, -0.3, 0));
            if (tickCount % 10 == 0 && Combat.hurt(owner, this, target, 2.0f, ModRegistry.GRAVITY_DAMAGE)) {
                if (target instanceof Player) hitPlayer = true;
                else hitMob = true;
            }
        }
        if (!meterGiven && (hitPlayer || hitMob)) {
            meterGiven = true;
            AbilityManager.gainMeter(owner, hitPlayer ? 30.0f : 15.0f);
        }
        if (tickCount >= 50) discard();
    }

    private void tickAwakened(ServerPlayer owner) {
        ServerLevel level = (ServerLevel) level();
        float radius = radiusOf(AWAKENED);
        if (tickCount <= 5) capture(owner, radius);
        // Rises for 30 ticks, then slams back to where it started.
        double height = tickCount < 30 ? tickCount * 0.4 : Math.max(0, 40 - tickCount) * 1.2;
        setPos(origin.x, origin.y + height, origin.z);
        if (tickCount < 40) {
            captured.forEach((id, anchor) -> {
                if (!(level.getEntity(id) instanceof LivingEntity target) || !target.isAlive()) return;
                if (target.position().distanceToSqr(anchor) > 0.1) target.teleportTo(anchor.x, anchor.y, anchor.z);
                Combat.setMotion(target, Vec3.ZERO);
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 5, 9));
            });
            if (tickCount == 28 || tickCount == 30 || tickCount == 32 || tickCount == 34) {
                int i = (tickCount - 28) / 2;
                Vec3 start = position().add(i % 2 == 0 ? 7 : -7, 12, i < 2 ? 7 : -7);
                MeteorEntity.spawn(owner, MeteorEntity.DECOR, start, position(), 0, 0, null);
            }
            return;
        }
        for (UUID id : captured.keySet()) {
            if (!(level.getEntity(id) instanceof LivingEntity target) || !target.isAlive()) continue;
            if (target.position().distanceTo(position()) > radius + 1) continue;
            Combat.setMotion(target, position().subtract(target.position()).scale(0.2).add(0, 0.2, 0));
            Combat.hurt(owner, this, target, Balance.C_SINGULARITY_DAMAGE, ModRegistry.DARK_MATTER_DAMAGE);
        }
        Combat.particles(level, ParticleTypes.EXPLOSION_EMITTER, position().add(0, 1, 0), 3, 2, 0);
        Combat.particles(level, ModRegistry.RING_PARTICLE.get(), position().add(0, 1, 0), 16, 4, 0);
        Combat.sound(level, position(), ModRegistry.IMPACT.get(), 4.0f, 0.6f);
        Combat.shake(level, position(), 25, 3.0f, 16);
        discard();
    }
}
