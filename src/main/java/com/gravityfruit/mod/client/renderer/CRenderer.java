package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.ability.CTimeline;
import com.gravityfruit.mod.entity.VortexEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Both forms of C. Everything depends only on the entity age, so all players see the same frames. */
public class CRenderer extends EntityRenderer<VortexEntity> {
    private static final int PURPLE = 0x8A22FF;
    private static final int LILAC = 0xC98CFF;
    private static final int BLUE = 0x2418C8;
    private static final int BLACK = 0x04000A;
    private static final int RED = 0xD01008;
    private static final ResourceLocation ROCK = new ResourceLocation("minecraft", "textures/block/blackstone.png");

    public CRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(VortexEntity entity) {
        return Fx.WHITE;
    }

    @Override
    public boolean shouldRender(VortexEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(VortexEntity entity, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        float age = entity.tickCount + partialTick;
        Fx fx = new Fx(stack, buffers);
        stack.pushPose();
        if (entity.getVariant() == VortexEntity.TAP) tap(fx, stack, entity, age, light);
        else held(fx, stack, entity, age, partialTick, light);
        stack.popPose();
        super.render(entity, yaw, partialTick, stack, buffers, light);
    }

    /** Black disc, white four pointed star and a wide purple spiral. */
    static void portal(Fx fx, double y, float size, float age) {
        fx.sprite(Fx.SWIRL, true, 0, y, 0, size * 3.0f, age * 11, BLUE, 0.9f);
        fx.sprite(Fx.SWIRL, true, 0, y, 0, size * 2.3f, age * 17, PURPLE, 1.0f);
        fx.sprite(Fx.SWIRL, true, 0, y, 0, size * 1.6f, age * 24, LILAC, 0.8f);
        fx.sprite(Fx.GLOW, false, 0, y, 0, size * 1.5f, 0, BLACK, 1.0f);
        fx.front(Fx.GLOW, false, 0, y, 0, size * 0.1f, size * 1.0f, 0, BLACK, 1.0f);
        fx.front(Fx.RING, true, 0, y, 0, size * 0.2f, size * 1.15f, age * 6, PURPLE, 1.0f);
        float pulse = 1 + 0.08f * Mth.sin(age * 0.9f);
        fx.front(Fx.STAR, true, 0, y, 0, size * 0.3f, size * 0.95f * pulse, 0, LILAC, 1.0f);
        fx.front(Fx.STAR, true, 0, y, 0, size * 0.32f, size * 0.6f * pulse, 0, 0xFFFFFF, 1.0f);
    }

    /** Curved black and purple blades circling the portal. */
    private static void blades(Fx fx, PoseStack stack, double y, float radius, float age, float alpha) {
        stack.pushPose();
        stack.translate(0, y, 0);
        for (int i = 0; i < 9; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(age * (13 + i % 3 * 4) + i * 41));
            stack.mulPose(Axis.ZP.rotationDegrees((i % 5 - 2) * 14));
            float size = radius * (0.55f + (i % 4) * 0.17f);
            fx.crescent(false, size, size * 0.14f, BLACK, 0.9f * alpha);
            if (i % 2 == 0) fx.crescent(true, size * 1.02f, size * 0.05f, PURPLE, alpha);
            stack.popPose();
        }
        stack.popPose();
    }

    private void tap(Fx fx, PoseStack stack, VortexEntity entity, float age, int light) {
        if (age < CTimeline.TAP_INK + 3) {
            float k = age / (CTimeline.TAP_INK + 3);
            SkillRenderer.puffs(fx, age, CTimeline.TAP_INK + 3, 34, 0.5f, 4.5f, 2.0f, 1.4f, PURPLE, true, 61);
            fx.sprite(Fx.RING, true, 0, -1.8, 0, 1.0f + 2 * k, 0, BLUE, 1 - k);
        }
        if (age >= CTimeline.TAP_INK && age < CTimeline.TAP_FLY + 4) {
            float k = (age - CTimeline.TAP_INK) / (CTimeline.TAP_FLY + 4 - CTimeline.TAP_INK);
            SkillRenderer.puffs(fx, age - CTimeline.TAP_INK, 12, 30, 0.5f, 4.0f, 1.0f, 1.8f, BLACK, false, 63);
            fx.sprite(Fx.GLOW, false, 0, -1, 0, 5.0f, 0, BLACK, 0.9f * (1 - k));
        }
        if (age >= CTimeline.TAP_FLY && age < CTimeline.TAP_IMPACT) {
            float size = 2.2f * Math.min(1.0f, (age - CTimeline.TAP_FLY + 2) / 10);
            portal(fx, 0, size, age);
            blades(fx, stack, 0, size * 2.0f, age, 1);
            // Black shadow dragged along the ground under the vortex.
            fx.decal(Fx.GLOW, false, -2.9, size * 2.3f, 0, BLACK, 0.95f);
            fx.decal(Fx.SMOKE, false, -2.87, size * 1.9f, age * 8, BLACK, 0.9f);
            for (int i = 0; i < 8; i++) {
                float angle = age * 0.09f + i * 0.8f;
                float r = 3.0f + i % 3;
                fx.block(Blocks.STONE.defaultBlockState(), Mth.cos(angle) * r, -2.2 + (i % 4) * 0.7,
                        Mth.sin(angle) * r, 0.25f + (i % 3) * 0.12f, age * 7 + i * 40, age * 5 + i * 20, light);
            }
        }
        float t = age - CTimeline.TAP_IMPACT;
        if (t < 0) return;
        float life = CTimeline.TAP_END - CTimeline.TAP_IMPACT;
        float fade = 1 - Mth.clamp((t - life + 25) / 25, 0, 1);
        float grow = Math.min(1.0f, t / 8);
        fx.sprite(Fx.GLOW, true, 0, 2, 0, 9, 0, 0xF4E8FF, 1 - t / 8);
        fx.decal(Fx.GLOW, false, 0.04, 9 * grow, 0, 0x14003A, fade);
        fx.decal(Fx.SMOKE, true, 0.08, 8 * grow, t * 1.5f, PURPLE, fade);
        fx.decal(Fx.SMOKE, true, 0.10, 6 * grow, -t * 2.2f, 0x5010E0, fade);
        SkillRenderer.slabs(fx, entity.level(), entity.position(), t, 9.5f, 18, life, light);
        SkillRenderer.slabs(fx, entity.level(), entity.position(), t - 4, 6.0f, 10, life - 4, light);
    }

    private void held(Fx fx, PoseStack stack, VortexEntity entity, float age, float partialTick, int light) {
        if (age < CTimeline.BURST) {
            Entity owner = entity.clientOwner();
            if (owner == null) return;
            Vec3 offset = owner.getPosition(partialTick).subtract(entity.getPosition(partialTick));
            Vec3 forward = Vec3.directionFromRotation(0, owner.getViewYRot(partialTick));
            stack.translate(offset.x + forward.x * 0.9, offset.y + 1.2, offset.z + forward.z * 0.9);
            float size = 0.15f + 0.75f * age / CTimeline.BURST;
            portal(fx, 0, size, age);
            SkillRenderer.puffs(fx, age % 12, 12, 12, 1.2f, 0.1f, 0.3f, 0.3f, BLACK, false, 67);
            return;
        }
        if (age < CTimeline.METEOR) {
            float grow = Math.min(1.0f, (age - CTimeline.BURST) / 6);
            float shrink = 1 - Mth.clamp((age - CTimeline.CONVERGE - 12) / 14, 0, 1);
            float size = 3.2f * grow * (0.35f + 0.65f * shrink);
            portal(fx, 0, size, age);
            rays(fx, size, age);
        }
        if (age >= CTimeline.CONVERGE && age < CTimeline.METEOR) {
            float k = (age - CTimeline.CONVERGE) / (CTimeline.METEOR - CTimeline.CONVERGE);
            for (int i = 0; i < Fx.count(22); i++) {
                float angle = Fx.rand(i, 71) * Mth.TWO_PI + k * 2;
                float r = (1 - k * k) * (6 + 4 * Fx.rand(i, 72));
                float y = (Fx.rand(i, 73) - 0.5f) * 10 * (1 - k * k);
                fx.block(Blocks.BLACKSTONE.defaultBlockState(), Mth.cos(angle) * r, y, Mth.sin(angle) * r,
                        0.5f + Fx.rand(i, 74), age * 9 + i * 30, age * 6 + i * 50, light);
            }
        }
        if (age >= CTimeline.METEOR - 6 && age < CTimeline.IMPACT) {
            float grow = Math.min(1.0f, (age - CTimeline.METEOR + 6) / 8);
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(age * 3));
            fx.body(ROCK, false, 3.0f * grow, 0.28f, 1);
            stack.popPose();
            for (int i = 0; i < Fx.count(18); i++) {
                float angle = i * 2.4f + age * 0.02f;
                float y = Mth.sin(i * 1.7f) * 2.5f;
                fx.sprite(Fx.SMOKE, false, Mth.cos(angle) * 3.4f, y, Mth.sin(angle) * 3.4f, 1.8f, i * 50 + age,
                        0x0C0608, 0.8f * grow);
            }
        }
        if (age >= CTimeline.IGNITE && age < CTimeline.DIVE + 4) {
            float k = (age - CTimeline.IGNITE) / (CTimeline.DIVE + 4 - CTimeline.IGNITE);
            fx.sprite(Fx.SWIRL, true, 0, 0, 0, 5 + 3 * k, age * 30, LILAC, 1 - k * 0.5f);
            fx.sprite(Fx.RING, true, 0, 0, 0, 3 + 7 * k, 0, 0xFFFFFF, 1 - k);
            rays(fx, 3.0f, age);
        }
        if (age >= CTimeline.DIVE && age < CTimeline.IMPACT) {
            for (int i = 0; i < 6; i++) {
                float x = (Fx.rand(i, 81) - 0.5f) * 4;
                float z = (Fx.rand(i, 82) - 0.5f) * 4;
                fx.streak(new Vector3f(x, 0, z), new Vector3f(x, 6 + i, z), 0.8f, RED, 1);
            }
            fx.sprite(Fx.GLOW, true, 0, 0, 0, 5.5f, 0, RED, 0.7f);
        }
        float t = age - CTimeline.IMPACT;
        if (t < 0) return;
        stack.translate(0, -entity.height(), 0);
        SkillRenderer.explosion(fx, stack, t, 9);
        SkillRenderer.slabs(fx, entity.level(), entity.position().add(0, -entity.height(), 0), t, 9, 18, 60, light);
        // Burning red shards raining down with fire tails.
        for (int i = 0; i < Fx.count(14); i++) {
            float fall = t - i * 2;
            if (fall < 0 || fall > 20) continue;
            float angle = Fx.rand(i, 91) * Mth.TWO_PI;
            float r = 3 + 8 * Fx.rand(i, 92);
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float y = 18 * (1 - fall / 20);
            fx.block(Blocks.RED_NETHER_BRICKS.defaultBlockState(), x, y, z, 0.9f, fall * 20, fall * 14, light);
            fx.streak(new Vector3f(x, y, z), new Vector3f(x + 0.6f, y + 4, z), 0.5f, RED, 1);
        }
        SkillRenderer.puffs(fx, t - 30, 46, 30, 2, 9, 5, 2.4f, 0x141014, false, 93);
    }

    private static void rays(Fx fx, float size, float age) {
        for (int i = 0; i < 16; i++) {
            float y = 1 - 2 * (i + 0.5f) / 16;
            float flat = Mth.sqrt(1 - y * y);
            float angle = i * 2.39996f + age * 0.03f;
            Vector3f dir = new Vector3f(Mth.cos(angle) * flat, y, Mth.sin(angle) * flat);
            float length = size * (2.4f + 0.7f * Mth.sin(age * 0.5f + i));
            fx.streak(new Vector3f(dir).mul(size * 0.8f), dir.mul(length), size * 0.12f,
                    i % 3 == 0 ? LILAC : PURPLE, 0.9f);
        }
    }
}
