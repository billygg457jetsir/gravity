package com.gravity.skill;

import com.gravity.config.GravityConfig;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;

public final class Vfx {
    private static int scaled(int n) {
        double m = Math.max(0, Math.min(3, GravityConfig.INSTANCE.particleMultiplier));
        return Math.min(300, (int) Math.round(n * m));
    }

    public static void burst(ServerWorld w, ParticleEffect p, Vec3d c, int count, double speed) {
        int n = scaled(count);
        if (n > 0) w.spawnParticles(p, c.x, c.y, c.z, n, 0.3, 0.3, 0.3, speed);
    }

    /** Một vòng hạt; speed > 0 thì nở ra ngoài. */
    public static void ring(ServerWorld w, ParticleEffect p, Vec3d c, double radius, int points, double speed) {
        int n = scaled(points);
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n, cos = Math.cos(a), sin = Math.sin(a);
            // count = 0: ba tham số sau là hướng vận tốc
            w.spawnParticles(p, c.x + cos * radius, c.y, c.z + sin * radius, 0, cos, 0, sin, speed);
        }
    }

    public static void ring(ServerWorld w, ParticleEffect p, Vec3d c, double radius, int points) {
        ring(w, p, c, radius, points, 0);
    }

    /** Hạt sinh trên mặt cầu rồi bay vào tâm. */
    public static void implode(ServerWorld w, ParticleEffect p, Vec3d c, double radius, int count) {
        int n = scaled(count);
        for (int i = 0; i < n; i++) {
            Vec3d d = new Vec3d(w.random.nextGaussian(), w.random.nextGaussian(), w.random.nextGaussian()).normalize();
            Vec3d at = c.add(d.multiply(radius));
            w.spawnParticles(p, at.x, at.y, at.z, 0, -d.x, -d.y, -d.z, radius / 20.0);
        }
    }

    public static void sound(ServerWorld w, Vec3d at, SoundEvent sound, float volume, float pitch) {
        w.playSound(null, at.x, at.y, at.z, sound, SoundCategory.PLAYERS, volume, pitch);
    }
}
