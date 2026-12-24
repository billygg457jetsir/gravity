package com.gravity.skill;

import com.gravity.ModContent;
import com.gravity.config.GravityConfig;
import com.gravity.entity.MeteorEntity;
import com.gravity.physics.GravityPhysics;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Thiết kế ĐỀ XUẤT, chưa dựa trên video tham khảo. */
public final class Skills {

    private static boolean valid(ServerPlayerEntity p, ServerWorld w) {
        return p.isAlive() && !p.isDisconnected() && p.getServerWorld() == w;
    }

    /** Điểm người chơi đang nhắm: sinh vật gần nhất trên tia nhìn, nếu không thì block. */
    private static Vec3d aim(ServerPlayerEntity p, double range) {
        Vec3d eye = p.getEyePos();
        Vec3d end = p.raycast(range, 1f, false).getPos();
        Vec3d diff = end.subtract(eye);
        Box box = p.getBoundingBox().stretch(diff).expand(1);
        EntityHitResult hit = ProjectileUtil.raycast(p, eye, end, box,
                (Entity e) -> e instanceof LivingEntity l && GravityPhysics.canAffect(p, l), diff.lengthSquared());
        return hit != null ? hit.getEntity().getPos() : end;
    }

    private static void damage(ServerWorld w, ServerPlayerEntity p, LivingEntity e, float amount) {
        e.damage(w.getDamageSources().playerAttack(p), amount);
    }

    /** Z - Trọng Áp: ép mục tiêu xuống đất. */
    static void crush(ServerPlayerEntity p, GravityConfig.Skill c) {
        ServerWorld w = p.getServerWorld();
        Vec3d at = aim(p, c.range);
        Vfx.sound(w, at, ModContent.S_CRUSH, 2f, 1f);
        Scheduler.add(age -> {
            if (!valid(p, w)) return false;
            if (age < 10) { // vòng báo trước hạ dần từ trên xuống
                Vfx.ring(w, ModContent.RING, at.add(0, 5 - age * 0.5, 0), c.radius, 28);
                Vfx.burst(w, ModContent.DISTORT, at.add(0, 2, 0), 3, 0.02);
                return true;
            }
            List<LivingEntity> hit = GravityPhysics.targets(w, p, at, c.radius, c.maxTargets);
            for (LivingEntity e : hit) {
                damage(w, p, e, c.damage);
                GravityPhysics.crush(e, c.strength);
                e.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, c.duration * 2, 3), p);
                SkillManager.stun(e, c.duration);
            }
            Vfx.ring(w, ModContent.SHOCKWAVE, at.add(0, 0.2, 0), 0.5, 36, c.radius / 10);
            Vfx.burst(w, ModContent.ROCK, at.add(0, 0.3, 0), 30, 0.2);
            return false;
        });
    }

    /** X - Lực Đẩy: đẩy văng, va vào tường thì chịu thêm sát thương. */
    static void repel(ServerPlayerEntity p, GravityConfig.Skill c) {
        ServerWorld w = p.getServerWorld();
        Vec3d center = p.getPos();
        List<LivingEntity> hit = GravityPhysics.targets(w, p, center, c.radius, c.maxTargets);
        for (LivingEntity e : hit) {
            damage(w, p, e, c.damage);
            GravityPhysics.push(e, center, c.knockback);
        }
        Vfx.ring(w, ModContent.WAVE, center.add(0, 1, 0), 1, 40, c.radius / 12);
        Vfx.burst(w, ModContent.DISTORT, center.add(0, 1, 0), 20, 0.3);
        Vfx.sound(w, center, ModContent.S_PUSH, 2f, 1f);
        Set<LivingEntity> slammed = new HashSet<>();
        Scheduler.add(age -> {
            if (!valid(p, w)) return false;
            for (LivingEntity e : hit) {
                if (age > 1 && e.isAlive() && e.horizontalCollision && slammed.add(e)) {
                    damage(w, p, e, c.damage * 0.5f);
                    Vfx.burst(w, ModContent.ROCK, e.getPos().add(0, 1, 0), 15, 0.2);
                }
            }
            if (age < c.duration) return true;
            Vfx.ring(w, ModContent.RING, center.add(0, 0.2, 0), c.radius, 36); // hiệu ứng kết thúc
            return false;
        });
    }

    /** C - Hố Đen: trường trọng lực hút và gây sát thương theo nhịp, kết thúc bằng vụ nổ. */
    static void blackHole(ServerPlayerEntity p, GravityConfig.Skill c) {
        ServerWorld w = p.getServerWorld();
        Vec3d center = aim(p, c.range).add(0, 2.5, 0);
        Vfx.sound(w, center, ModContent.S_HOLE, 2.5f, 1f);
        Scheduler.add(age -> {
            if (!valid(p, w)) return false;
            if (age % 2 == 0) {
                Vfx.burst(w, ModContent.CORE, center, 3, 0.005);
                Vfx.implode(w, ModContent.ENERGY, center, c.radius * 0.6, 10);
                double a = age * 0.3;
                for (int k = 0; k < 2; k++) {
                    Vec3d o = center.add(Math.cos(a + k * Math.PI) * 2, Math.sin(a * 0.5) * 0.5, Math.sin(a + k * Math.PI) * 2);
                    Vfx.burst(w, ModContent.ORB, o, 1, 0);
                }
            }
            if (age % 3 == 0) {
                for (LivingEntity e : GravityPhysics.targets(w, p, center, c.radius, c.maxTargets)) {
                    GravityPhysics.pull(e, center, c.strength);
                    if (age % 21 == 0) damage(w, p, e, c.damage);
                }
            }
            if (age < c.duration) return true;
            for (LivingEntity e : GravityPhysics.targets(w, p, center, c.radius * 0.6, c.maxTargets)) {
                damage(w, p, e, c.damage * 4);
                GravityPhysics.push(e, center, c.knockback);
            }
            Vfx.burst(w, ModContent.BLAST, center, 50, 0.5);
            Vfx.sound(w, center, ModContent.S_IMPACT, 2f, 1.4f);
            return false;
        });
    }

    /** V - Thiên Thạch. */
    static void meteor(ServerPlayerEntity p, GravityConfig.Skill c) {
        ServerWorld w = p.getServerWorld();
        Vec3d target = aim(p, c.range);
        Vec3d from = target.add(-10, 30, -10);
        Vfx.ring(w, ModContent.RING, target.add(0, 0.2, 0), c.radius, 48);
        Vfx.ring(w, ModContent.DISTORT, from, 4, 32);
        Vfx.sound(w, target, ModContent.S_METEOR, 4f, 1f);
        Scheduler.add(age -> {
            if (!valid(p, w)) return false;
            if (age < 20) return true;
            MeteorEntity meteor = new MeteorEntity(ModContent.METEOR, w);
            meteor.launch(p, from, target);
            w.spawnEntity(meteor);
            return false;
        });
    }

    /** F - Chuyển Trọng Lực: lướt theo hướng nhìn; giữ Shift để nhấc đối thủ lơ lửng. */
    static void shift(ServerPlayerEntity p, GravityConfig.Skill c) {
        ServerWorld w = p.getServerWorld();
        Vfx.sound(w, p.getPos(), ModContent.S_DASH, 1.5f, 1f);
        if (p.isSneaking()) {
            List<LivingEntity> hit = GravityPhysics.targets(w, p, p.getPos(), c.radius, c.maxTargets);
            Scheduler.add(age -> {
                if (!valid(p, w)) return false;
                for (LivingEntity e : hit) {
                    if (!e.isAlive() || e.getWorld() != w) continue;
                    if (age % 3 == 0) {
                        GravityPhysics.lift(e, age < 12 ? c.strength * 0.5 : 0.08);
                        Vfx.ring(w, ModContent.RING, e.getPos(), 0.8, 8);
                        Vfx.burst(w, ModContent.ROCK, e.getPos(), 2, 0.05);
                    }
                }
                if (age < c.duration) return true;
                for (LivingEntity e : hit) {
                    if (!e.isAlive() || e.getWorld() != w) continue;
                    damage(w, p, e, c.damage);
                    GravityPhysics.crush(e, 1.0);
                }
                return false;
            });
        } else {
            Vec3d dir = p.getRotationVector();
            GravityPhysics.setVelocity(p, dir.multiply(c.knockback).add(0, 0.25, 0));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, c.duration * 2, 0, false, false));
            Scheduler.add(age -> {
                if (!valid(p, w)) return false;
                p.fallDistance = 0;
                Vfx.burst(w, ModContent.TRAIL, p.getPos().add(0, 0.8, 0), 4, 0.02);
                return age < c.duration;
            });
        }
    }
}
