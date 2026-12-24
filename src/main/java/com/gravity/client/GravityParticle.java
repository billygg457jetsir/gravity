package com.gravity.client;

import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.particle.SpriteProvider;
import net.minecraft.client.world.ClientWorld;

public class GravityParticle extends SpriteBillboardParticle {
    private final float baseScale, spin;

    GravityParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz,
                    SpriteProvider sprites, int age, float size, float gravity, float spin) {
        super(world, x, y, z);
        this.velocityX = vx;
        this.velocityY = vy;
        this.velocityZ = vz;
        this.maxAge = age + this.random.nextInt(Math.max(1, age / 3));
        this.baseScale = size * (0.8f + this.random.nextFloat() * 0.4f);
        this.scale = 0;
        this.spin = spin;
        this.gravityStrength = gravity;
        this.velocityMultiplier = 0.92f;
        this.collidesWithWorld = gravity > 0.5f;
        setSprite(sprites);
    }

    @Override
    public void tick() {
        prevAngle = angle;
        super.tick();
        angle += spin;
        float t = (float) age / maxAge;
        scale = baseScale * Math.min(1f, t * 5f); // xuất hiện
        setAlpha(t < 0.6f ? 1f : Math.max(0f, (1f - t) / 0.4f)); // biến mất
    }

    @Override
    protected int getBrightness(float tint) {
        return 0xF000F0;
    }

    @Override
    public ParticleTextureSheet getType() {
        return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
    }
}
