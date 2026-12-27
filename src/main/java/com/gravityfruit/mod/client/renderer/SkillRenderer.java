package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.entity.SkillEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Visuals of Z and X, following the reference video. */
public class SkillRenderer extends EntityRenderer<SkillEntity> {
    private static final int PURPLE = 0x8A22FF;
    private static final int LILAC = 0xC98CFF;
    private static final int DEEP = 0x2A0A55;
    private static final int BLACK = 0x07000F;
    private static final int BLUE = 0x2430E0;
    private static final int SMOKE_GREY = 0x6E625C;
    private static final int FIRE = 0xFF5A14;
    private static final int EMBER = 0xC01004;
    private static final int YELLOW = 0xFFC860;

    public SkillRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SkillEntity entity) {
        return Fx.WHITE;
    }

    @Override
    public boolean shouldRender(SkillEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(SkillEntity skill, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        float age = skill.tickCount + partialTick;
        float t = skill.charging() ? -1 : Math.max(0, age - skill.released());
        Fx fx = new Fx(stack, buffers);
        Entity owner = skill.clientOwner();
        stack.pushPose();
        switch (skill.getVariant()) {
            case SkillEntity.Z -> push(fx, stack, skill, owner, age, t, partialTick, light);
            default -> XRenderer.draw(fx, stack, skill, owner, age, partialTick, light);
        }
        stack.popPose();
        super.render(skill, yaw, partialTick, stack, buffers, light);
    }

    // ---------------------------------------------------------------- shared pieces

    static BlockState ground(Level level, Vec3 center, double dx, double dz) {
        BlockPos pos = BlockPos.containing(center.x + dx, center.y - 0.5, center.z + dz);
        BlockState state = level.getBlockState(pos);
        return state.getRenderShape() == RenderShape.MODEL ? state : Blocks.STONE.defaultBlockState();
    }

    /** Puts the origin on the owner while the entity lags behind. */
    private static void follow(PoseStack stack, SkillEntity skill, Entity owner, float partialTick) {
        if (owner == null) return;
        Vec3 offset = owner.getPosition(partialTick).subtract(skill.getPosition(partialTick));
        stack.translate(offset.x, offset.y, offset.z);
    }

    /** Dark sphere, purple halo, swirl and the four pointed star: the core seen in X, C and V. */
    private static void core(Fx fx, double x, double y, double z, float size, float age) {
        float pulse = 1 + 0.08f * Mth.sin(age * 0.9f);
        fx.sprite(Fx.GLOW, false, x, y, z, size * 1.9f * pulse, 0, BLACK, 0.85f);
        fx.sprite(Fx.SWIRL, true, x, y, z, size * 2.3f, age * 14, PURPLE, 1.0f);
        fx.sprite(Fx.SWIRL, true, x, y, z, size * 1.7f, -age * 19, LILAC, 0.7f);
        fx.sprite(Fx.RING, true, x, y, z, size * 1.35f * pulse, age * 4, PURPLE, 0.9f);
        fx.sprite(Fx.STAR, true, x, y, z, size * 1.25f * pulse, 0, LILAC, 1.0f);
        fx.sprite(Fx.STAR, true, x, y, z, size * 0.7f * pulse, 0, 0xFFFFFF, 1.0f);
    }

    /** Long curved trails circling a point on tilted orbits. */
    private static void trails(Fx fx, PoseStack stack, float radius, float age, int amount, float alpha) {
        for (int i = 0; i < amount; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(age * (9 + i % 4 * 3) + i * 47));
            stack.mulPose(Axis.ZP.rotationDegrees((i % 5 - 2) * 12));
            stack.mulPose(Axis.XP.rotationDegrees((i % 3 - 1) * 10));
            float size = radius * (0.4f + (i % 5) * 0.14f);
            fx.crescent(false, size, size * 0.13f, i % 2 == 0 ? BLACK : DEEP, 0.85f * alpha);
            fx.crescent(true, size * 1.01f, size * 0.05f, PURPLE, alpha);
            stack.popPose();
        }
    }

    /** Puffs that spread out, rise and fade. */
    static void puffs(Fx fx, float t, float life, int amount, float from, float to, float rise,
                              float size, int rgb, boolean glow, int salt) {
        if (t < 0 || t > life) return;
        float k = t / life;
        float ease = 1 - (1 - k) * (1 - k);
        for (int i = 0; i < Fx.count(amount); i++) {
            float angle = Fx.rand(i, salt) * Mth.TWO_PI;
            float spread = Mth.lerp(ease, from, to) * (0.3f + 0.7f * Fx.rand(i, salt + 1));
            float height = 0.3f + rise * ease * Fx.rand(i, salt + 2);
            fx.sprite(glow ? Fx.GLOW : Fx.SMOKE, glow, Mth.cos(angle) * spread, height, Mth.sin(angle) * spread,
                    size * (0.6f + Fx.rand(i, salt + 3)) * (0.5f + ease), Fx.rand(i, salt + 4) * 360 + t * 2,
                    rgb, Math.min(1.0f, (1 - k) * 1.6f));
        }
    }

    /** Small black and purple motes drifting around a point. */
    private static void motes(Fx fx, float age, float radius, int amount) {
        for (int i = 0; i < Fx.count(amount); i++) {
            float angle = Fx.rand(i, 1) * Mth.TWO_PI + age * (0.03f + 0.05f * Fx.rand(i, 2));
            float r = radius * (0.15f + 0.85f * Fx.rand(i, 3));
            float y = (Fx.rand(i, 4) * radius * 0.6f + age * 0.04f) % (radius * 0.6f + 0.1f);
            boolean dark = i % 2 == 0;
            fx.sprite(Fx.GLOW, !dark, Mth.cos(angle) * r, y, Mth.sin(angle) * r, dark ? 0.2f : 0.14f, 0,
                    dark ? BLACK : LILAC, 1.0f);
        }
    }

    /** Slabs of the real ground thrust up in a ring and tilted outwards, leaving a crater look. */
    static void slabs(Fx fx, Level level, Vec3 center, float t, float radius, int amount, float life, int light) {
        if (t < 0 || t > life) return;
        float rise = Math.min(1.0f, t / 6) * (1 - Mth.clamp((t - life + 15) / 15, 0, 1));
        for (int i = 0; i < Fx.count(amount); i++) {
            float angle = Mth.TWO_PI * i / Fx.count(amount) + Fx.rand(i, 11) * 0.2f;
            float r = radius * (0.75f + 0.25f * Fx.rand(i, 12));
            double x = Mth.cos(angle) * r;
            double z = Mth.sin(angle) * r;
            fx.block(ground(level, center, x, z), x, -0.6 + rise * (0.6 + Fx.rand(i, 13)), z,
                    (1.0f + Fx.rand(i, 14)) * rise, -angle * Mth.RAD_TO_DEG, rise * (20 + 25 * Fx.rand(i, 15)), light);
        }
    }

    /** White flash, fireball, flames, embers and black smoke. */
    static void explosion(Fx fx, PoseStack stack, float t, float radius) {
        if (t < 0 || t > 55) return;
        float grow = 1 - (float) Math.pow(1 - Math.min(1.0f, t / 14), 3);
        float fade = 1 - Mth.clamp((t - 18) / 30, 0, 1);
        fx.sprite(Fx.GLOW, true, 0, radius * 0.3, 0, radius * (1.5f + grow), 0, 0xFFF0D0, 1 - t / 8);
        stack.pushPose();
        stack.translate(0, radius * 0.25 * grow, 0);
        stack.mulPose(Axis.YP.rotationDegrees(t * 2));
        fx.sphere(false, radius * 0.7f * grow, 0.55f, EMBER, 0.85f * fade);
        fx.sphere(true, radius * 0.55f * grow, 0.45f, FIRE, fade);
        fx.sphere(true, radius * 0.3f * grow, 0.3f, YELLOW, fade * (1 - t / 30));
        stack.popPose();
        puffs(fx, t, 30, 40, 0.5f, radius * 1.2f, radius * 0.8f, radius * 0.18f, FIRE, true, 21);
        puffs(fx, t, 24, 30, 1, radius * 1.7f, radius, 0.25f, YELLOW, true, 31);
        puffs(fx, t - 6, 49, 34, radius * 0.3f, radius * 1.1f, radius * 0.9f, radius * 0.22f, 0x1A0C0A, false, 41);
        fx.decal(Fx.RING, true, 0.15, radius * (0.4f + 1.4f * grow), 0, YELLOW, 1 - t / 18);
        fx.decal(Fx.SMOKE, true, 0.08, radius * 1.1f, 0, EMBER, fade);
    }

    // ---------------------------------------------------------------- Z: Gravity Push

    private static void push(Fx fx, PoseStack stack, SkillEntity skill, Entity owner, float age, float t,
                             float partialTick, int light) {
        float radius = skill.radius();
        if (t < 0) {
            follow(stack, skill, owner, partialTick);
            float grow = Math.min(1.0f, age / 16);
            float r = radius * grow;
            stack.pushPose();
            stack.translate(0, 1, 0);
            // Glassy dome with a purple rim, seen as a camera facing circle.
            fx.dome(r, 0x6A5A90, 0.12f);
            fx.sprite(Fx.RING, true, 0, 0, 0, r * 1.12f, 0, PURPLE, 0.75f * grow);
            fx.sprite(Fx.GLOW, true, 0, 0, 0, 1.6f, 0, PURPLE, 0.9f);
            fx.sprite(Fx.SWIRL, true, 0, 0, 0, 1.8f, age * 25, LILAC, 0.8f);
            trails(fx, stack, r, age, 10, grow);
            motes(fx, age, r, 40);
            stack.popPose();
            puffs(fx, age % 24, 24, 10, r * 0.6f, 0.5f, 1.5f, 0.9f, 0x241C2C, false, 3);
            fx.decal(Fx.SWIRL, false, 0.06, r * 0.8f, age * 6, BLACK, 0.6f);
            return;
        }
        float fade = 1 - Mth.clamp((t - 24) / 26, 0, 1);
        float grow = Math.min(1.0f, t / 6);
        fx.sprite(Fx.GLOW, true, 0, 1.5, 0, radius * 1.6f, 0, 0xF0D8FF, 1 - t / 7);
        stack.pushPose();
        stack.translate(0, 1, 0);
        fx.sprite(Fx.RING, true, 0, 0, 0, radius * Math.max(0.1f, 1.2f - t / 10), 0, LILAC, 1 - t / 10);
        stack.popPose();
        // Glowing violet ground that turns black as it cools.
        fx.decal(Fx.GLOW, false, 0.05, radius * 1.2f * grow, 0, BLACK, 0.9f * fade);
        fx.decal(Fx.SMOKE, true, 0.09, radius * grow, t * 3, PURPLE, 1 - t / 30);
        fx.decal(Fx.SMOKE, true, 0.11, radius * 0.7f * grow, -t * 4, LILAC, 1 - t / 22);
        fx.decal(Fx.RING, true, 0.13, radius * (0.3f + t / 8), 0, LILAC, 1 - t / 12);
        puffs(fx, t, 28, 45, 1, radius, 1.5f, 0.6f, PURPLE, true, 5);
        puffs(fx, t - 3, 45, 34, radius * 0.4f, radius * 1.15f, 3.5f, 1.7f, SMOKE_GREY, false, 7);
        slabs(fx, skill.level(), skill.position(), t, radius * 0.9f, 20, SkillEntity.Z_END, light);
    }
}
