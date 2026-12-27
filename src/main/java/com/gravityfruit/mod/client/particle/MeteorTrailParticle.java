package com.gravityfruit.mod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

public class MeteorTrailParticle extends TextureSheetParticle {
    protected MeteorTrailParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed,
            SpriteSet sprites) {
        super(level, x, y, z);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.lifetime = 20;
        this.quadSize = 0.45f;
        this.hasPhysics = false;
        this.gravity = 0.0f;
        this.friction = 0.96f;
        setColor(0.85f, 0.2f, 0.9f);
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = age / (float) lifetime;
        quadSize = Math.max(0.0f, 0.45f * (1.0f - progress));
        alpha = Math.max(0.0f, 0.9f - progress);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new MeteorTrailParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
