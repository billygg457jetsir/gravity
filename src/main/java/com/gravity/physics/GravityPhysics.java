package com.gravity.physics;

import com.gravity.config.GravityConfig;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.Comparator;
import java.util.List;

public final class GravityPhysics {
    private static final double MIN_DISTANCE = 1.0;
    private static final double MAX_FORCE = 1.2;
    private static final double MAX_SPEED = 2.5;

    public static boolean canAffect(ServerPlayerEntity caster, LivingEntity e) {
        if (e == caster || !e.isAlive() || e.isSpectator() || e instanceof ArmorStandEntity) return false;
        if (e instanceof TameableEntity t && caster.getUuid().equals(t.getOwnerUuid())) return false;
        if (e instanceof PlayerEntity p) {
            if (p.isCreative() || !caster.server.isPvpEnabled()) return false;
            if (!GravityConfig.INSTANCE.friendlyFire && !caster.shouldDamagePlayer(p)) return false;
        }
        return true;
    }

    public static List<LivingEntity> targets(ServerWorld w, ServerPlayerEntity caster, Vec3d center, double radius, int max) {
        Box box = new Box(center, center).expand(radius);
        return w.getEntitiesByClass(LivingEntity.class, box,
                        e -> canAffect(caster, e) && e.getPos().squaredDistanceTo(center) <= radius * radius)
                .stream()
                .sorted(Comparator.comparingDouble(e -> e.getPos().squaredDistanceTo(center)))
                .limit(Math.max(0, max))
                .toList();
    }

    public static void setVelocity(LivingEntity e, Vec3d v) {
        if (v.length() > MAX_SPEED) v = v.normalize().multiply(MAX_SPEED);
        e.setVelocity(v);
        e.velocityModified = true;
    }

    /** Vận tốc server của người chơi không phản ánh chuyển động thật nên không cộng dồn. */
    private static Vec3d base(LivingEntity e) {
        return e instanceof PlayerEntity ? Vec3d.ZERO : e.getVelocity();
    }

    public static void pull(LivingEntity e, Vec3d center, double strength) {
        Vec3d diff = center.subtract(e.getPos());
        double distance = diff.length();
        if (distance < 0.3) return;
        double force = Math.min(MAX_FORCE, strength / Math.max(distance, MIN_DISTANCE));
        setVelocity(e, base(e).multiply(0.6).add(diff.normalize().multiply(force)));
    }

    public static void push(LivingEntity e, Vec3d center, double strength) {
        Vec3d diff = e.getPos().subtract(center);
        Vec3d flat = new Vec3d(diff.x, 0, diff.z);
        Vec3d dir = flat.lengthSquared() < 0.01 ? new Vec3d(1, 0, 0) : flat.normalize();
        setVelocity(e, dir.multiply(strength).add(0, 0.45, 0));
    }

    public static void lift(LivingEntity e, double upward) {
        Vec3d v = base(e);
        setVelocity(e, new Vec3d(v.x * 0.5, upward, v.z * 0.5));
        e.fallDistance = 0;
    }

    public static void crush(LivingEntity e, double strength) {
        setVelocity(e, new Vec3d(0, -strength, 0));
    }
}
