package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.entity.M1Entity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The three M1 looks of the video (about 4:28 to 5:56). */
public class M1Renderer extends EntityRenderer<M1Entity> {
    private static final int PURPLE = 0x8A22FF;
    private static final int LILAC = 0xC98CFF;
    private static final int BLUE = 0x2814D8;
    private static final int DARK = 0x0A0018;
    private static final int RED = 0xC81004;
    private static final int ORANGE = 0xFF7A18;

    public M1Renderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(M1Entity entity) {
        return Fx.WHITE;
    }

    @Override
    public boolean shouldRender(M1Entity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(M1Entity entity, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        Fx fx = new Fx(stack, buffers);
        Vec3 hand = entity.start();
        int variant = entity.getVariant();
        int hit = M1Entity.hitTick(variant);
        muzzle(fx, hand, age);
        if (variant == M1Entity.SLAM) slam(fx, entity, age, hit, light);
        else if (variant == M1Entity.LINE) line(fx, stack, entity, hand, age, hit, light);
        else meteor(fx, stack, entity, hand, age, hit, light);
        super.render(entity, yaw, partialTick, stack, buffers, light);
    }

    /** Ringed burst with blue spikes at the caster's hand. */
    private static void muzzle(Fx fx, Vec3 hand, float age) {
        if (age >= 10) return;
        float k = age / 10;
        fx.sprite(Fx.RING, true, hand.x, hand.y, hand.z, 0.6f + 1.2f * k, 0, LILAC, 1 - k);
        fx.sprite(Fx.GLOW, true, hand.x, hand.y, hand.z, 1.1f, 0, BLUE, 1 - k);
        for (int i = 0; i < 10; i++) {
            float a = Mth.TWO_PI * i / 10;
            Vector3f dir = new Vector3f(Mth.cos(a), Mth.sin(a * 2) * 0.4f, Mth.sin(a));
            fx.streak(new Vector3f(dir).mul(0.3f).add((float) hand.x, (float) hand.y, (float) hand.z),
                    dir.mul(1.2f + k).add((float) hand.x, (float) hand.y, (float) hand.z), 0.1f, PURPLE, 1 - k);
        }
    }

    private static void star(Fx fx, double x, double y, double z, float size) {
        fx.sprite(Fx.GLOW, true, x, y, z, size * 1.4f, 0, BLUE, 0.9f);
        fx.sprite(Fx.STAR, true, x, y, z, size, 0, LILAC, 1);
        fx.sprite(Fx.STAR, true, x, y, z, size * 0.65f, 0, 0xFFFFFF, 1);
    }

    private static void slam(Fx fx, M1Entity entity, float age, int hit, int light) {
        if (age < hit) {
            float grow = Math.min(1.0f, age / 12);
            float pulse = (age % 8) / 8;
            star(fx, 0, 1.3, 0, 1.3f * grow);
            fx.sprite(Fx.RING, true, 0, 1.3, 0, 1.0f + pulse * 0.9f, 0, LILAC, 1 - pulse * 0.6f);
            fx.decal(Fx.GLOW, false, 0.04, 4.5f * grow, 0, DARK, 0.8f);
            return;
        }
        float t = age - hit;
        float fade = 1 - Mth.clamp((t - 30) / 20, 0, 1);
        // Bright violet flash on the ground that cools into a black pool.
        fx.decal(Fx.GLOW, false, 0.05, 5.5f, 0, DARK, fade);
        fx.decal(Fx.SMOKE, false, 0.07, 4.5f, t * 2, DARK, fade);
        fx.decal(Fx.SMOKE, true, 0.10, 5.0f, t * 9, PURPLE, 1 - t / 10);
        fx.decal(Fx.RING, true, 0.12, 2.0f + t * 0.5f, 0, LILAC, 1 - t / 10);
        SkillRenderer.slabs(fx, entity.level(), entity.position(), t, 4.2f, 16, 50, light);
        SkillRenderer.puffs(fx, t, 45, 16, 1.5f, 5.0f, 2.5f, 1.4f, 0x8A8480, false, 401);
    }

    private static void line(Fx fx, PoseStack stack, M1Entity entity, Vec3 hand, float age, int hit, int light) {
        Vec3 from = new Vec3(hand.x, 1.2, hand.z);
        Vec3 near = from.lerp(new Vec3(0, 1.2, 0), 0.25);
        Vec3 far = new Vec3(0, 1.2, 0);
        if (age < hit) {
            // The beam runs from the far end back toward the star near the caster.
            Vec3 head = far.lerp(near, Math.min(1.0f, age / 8));
            fx.streak(far.toVector3f(), head.toVector3f(), 0.16f, PURPLE, 1);
            fx.streak(far.toVector3f(), head.toVector3f(), 0.06f, 0xFFFFFF, 1);
            for (int i = 0; i < 5; i++) {
                Vec3 p = far.lerp(head, (i / 5.0f + age * 0.09f) % 1);
                fx.sprite(Fx.STAR, true, p.x, p.y, p.z, 0.45f, 45, LILAC, 1);
            }
            star(fx, head.x, head.y, head.z, 0.9f);
            fx.sprite(Fx.RING, true, head.x, head.y, head.z, 0.9f, 0, LILAC, 0.9f);
            return;
        }
        float t = age - hit;
        float fade = 1 - Mth.clamp((t - 30) / 20, 0, 1);
        for (int i = 0; i <= 8; i++) {
            Vec3 p = near.lerp(far, i / 8.0f);
            stack.pushPose();
            stack.translate(p.x, 0, p.z);
            fx.decal(Fx.GLOW, false, 0.05 + i * 0.002, 2.0f, 0, DARK, fade);
            if (i % 2 == 0) {
                SkillRenderer.slabs(fx, entity.level(), entity.position().add(p.x, 0, p.z), t - i * 0.5f, 1.6f, 4,
                        45, light);
                SkillRenderer.puffs(fx, t - i, 40, 6, 0.4f, 2.0f, 3.0f, 1.3f, 0x9A948E, false, 410 + i);
            }
            stack.popPose();
        }
        fx.streak(near.add(0, -1, 0).toVector3f(), far.add(0, -1, 0).toVector3f(), 0.3f, BLUE, 1 - t / 14);
    }

    private static void meteor(Fx fx, PoseStack stack, M1Entity entity, Vec3 hand, float age, int hit, int light) {
        Vector3f from = hand.toVector3f();
        Vector3f sky = new Vector3f(from.x * 0.5f, 11, from.z * 0.5f);
        if (age < 20) {
            float k = Math.min(1.0f, age / 7);
            Vector3f head = new Vector3f(from).lerp(sky, k);
            fx.streak(from, head, 0.18f, PURPLE, 1);
            fx.streak(from, head, 0.06f, 0xFFFFFF, 1);
            star(fx, head.x, head.y, head.z, 0.9f);
            fx.sprite(Fx.RING, true, head.x, head.y, head.z, 1.2f, 0, LILAC, 1);
            // Spiral rings climbing the beam.
            stack.pushPose();
            stack.translate(from.x, from.y, from.z);
            for (int i = 0; i < 3; i++) {
                float c = (age / 10 + i / 3.0f) % 1;
                fx.decal(Fx.RING, true, c * 4, 1.6f - c, age * 20, LILAC, 1 - c);
            }
            stack.popPose();
        }
        float t = age - hit;
        if (age >= 16 && t < 0) {
            float k = (age - 16) / (hit - 16);
            for (int i = 0; i < 3; i++) {
                float x = (i - 1) * 2.2f * (1 - k * 0.5f);
                float y = 18 * (1 - k * k) + i;
                fx.block(Blocks.MAGMA_BLOCK.defaultBlockState(), x, y, 0, 1.1f, age * 20 + i * 40, age * 15,
                        LightTexture.FULL_BRIGHT);
                fx.sprite(Fx.GLOW, true, x, y, 0, 1.8f, 0, ORANGE, 0.9f);
                fx.streak(new Vector3f(x, y, 0), new Vector3f(x, y + 6, 0), 0.7f, RED, 1);
            }
        }
        if (t < 0) return;
        float fade = 1 - Mth.clamp((t - 30) / 20, 0, 1);
        fx.decal(Fx.SMOKE, false, 0.05, 6.0f, 0, 0x120404, fade);
        fx.decal(Fx.SMOKE, true, 0.08, 5.0f, t * 3, RED, fade);
        fx.decal(Fx.SMOKE, true, 0.10, 3.5f, -t * 4, ORANGE, 1 - t / 36);
        SkillRenderer.explosion(fx, stack, t, 5.5f);
        SkillRenderer.slabs(fx, entity.level(), entity.position(), t, 4.5f, 14, 50, light);
        SkillRenderer.puffs(fx, t - 4, 46, 22, 1, 6, 4, 1.8f, 0x200808, false, 420);
    }
}
