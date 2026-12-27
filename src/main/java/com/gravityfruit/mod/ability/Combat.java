package com.gravityfruit.mod.ability;

import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.network.CameraShakeS2CPacket;
import com.gravityfruit.mod.network.ModNetwork;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.List;

/** Targeting, damage, raycasts and effects shared by every move. */
public final class Combat {
    public static boolean isTarget(ServerPlayer owner, Entity entity) {
        if (!(entity instanceof LivingEntity living) || entity == owner || !living.isAlive()) return false;
        if (entity instanceof ArmorStand || entity.isSpectator()) return false;
        if (!GravityConfig.FRIENDLY_FIRE.get() && owner.isAlliedTo(entity)) return false;
        if (entity instanceof OwnableEntity pet && owner.getUUID().equals(pet.getOwnerUUID())) return false;
        if (entity instanceof Player other) {
            return !other.isCreative() && owner.server.isPvpAllowed() && owner.canHarmPlayer(other);
        }
        return true;
    }

    public static List<LivingEntity> targets(ServerPlayer owner, Vec3 center, double radius) {
        AABB box = new AABB(center, center).inflate(radius + 2);
        return owner.level().getEntitiesOfClass(LivingEntity.class, box, e -> isTarget(owner, e)
                && e.getBoundingBox().getCenter().distanceTo(center) <= radius + e.getBbWidth() / 2);
    }

    public static boolean hurt(ServerPlayer owner, @Nullable Entity direct, LivingEntity target, float amount,
                               ResourceKey<DamageType> type) {
        if (target.getType().is(ModRegistry.SEA_MONSTERS)) amount *= 1.25f;
        if (target instanceof Player) amount *= GravityConfig.PLAYER_MULTIPLIER.get().floatValue();
        // Only the Wither and the Ender Dragon (and modded bosses like them) refuse dimension travel.
        else if (!target.canChangeDimensions()) amount *= GravityConfig.BOSS_MULTIPLIER.get().floatValue();
        DamageSource source = new DamageSource(
                target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type),
                direct == null ? owner : direct, owner);
        // Rapid multi-hit moves would otherwise be swallowed by vanilla invulnerability frames.
        target.invulnerableTime = 0;
        return target.hurt(source, amount);
    }

    public static void setMotion(Entity entity, Vec3 motion) {
        entity.setDeltaMovement(motion);
        entity.hasImpulse = true;
        entity.hurtMarked = true;
    }

    public static BlockHitResult blockRay(Entity viewer, Vec3 from, Vec3 to) {
        return viewer.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, viewer));
    }

    public static BlockHitResult lookBlock(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        return blockRay(player, eye, eye.add(player.getLookAngle().scale(range)));
    }

    @Nullable
    public static LivingEntity lookEntity(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 end = lookBlock(player, range).getLocation();
        LivingEntity best = null;
        double bestDistance = Double.MAX_VALUE;
        for (LivingEntity entity : player.level().getEntitiesOfClass(LivingEntity.class,
                new AABB(eye, end).inflate(1.5), e -> isTarget(player, e))) {
            AABB box = entity.getBoundingBox().inflate(0.3);
            if (box.contains(eye) || box.clip(eye, end).isPresent()) {
                double distance = entity.distanceToSqr(eye);
                if (distance < bestDistance) {
                    best = entity;
                    bestDistance = distance;
                }
            }
        }
        return best;
    }

    /** The point under the crosshair: an entity, else a block, else the end of the range. */
    public static Vec3 aimPoint(ServerPlayer player, double range) {
        LivingEntity entity = lookEntity(player, range);
        return entity != null ? entity.getBoundingBox().getCenter() : lookBlock(player, range).getLocation();
    }

    public static double distanceToSegment(Vec3 point, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lengthSqr = ab.lengthSqr();
        double t = lengthSqr < 1.0E-6 ? 0 : Math.max(0, Math.min(1, point.subtract(a).dot(ab) / lengthSqr));
        return point.distanceTo(a.add(ab.scale(t)));
    }

    public static void particles(ServerLevel level, ParticleOptions type, Vec3 pos, int count,
                                 double spread, double speed) {
        for (ServerPlayer viewer : level.players()) {
            level.sendParticles(viewer, type, true, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
        }
    }

    public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    public static void shake(ServerLevel level, Vec3 pos, double radius, float intensity, int ticks) {
        if (!level.getGameRules().getBoolean(ModRegistry.SCREEN_SHAKE)) return;
        float trauma = Math.min(1.0f, intensity / 3.5f);
        for (ServerPlayer viewer : level.players()) {
            if (viewer.position().distanceTo(pos) <= radius) {
                shake(viewer, trauma, trauma / Math.max(1, ticks), intensity, 0);
            }
        }
    }

    public static void shake(ServerPlayer viewer, float trauma, float decay, float roll, float fov) {
        if (!viewer.level().getGameRules().getBoolean(ModRegistry.SCREEN_SHAKE)) return;
        ModNetwork.send(viewer, new CameraShakeS2CPacket(trauma, decay, roll, fov));
    }

    private Combat() {}
}
