package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.config.GravityConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;

/**
 * Textured effect pieces. "glow" pieces are additive (light), the others alpha blended (dark matter, smoke).
 * A buffer is requested right before each piece is written, so render types never interleave.
 */
final class Fx {
    static final ResourceLocation WHITE = GravityFruitMod.id("textures/entity/white.png");
    static final ResourceLocation GLOW = GravityFruitMod.id("textures/fx/glow.png");
    static final ResourceLocation STAR = GravityFruitMod.id("textures/fx/star.png");
    static final ResourceLocation RING = GravityFruitMod.id("textures/fx/ring.png");
    static final ResourceLocation SWIRL = GravityFruitMod.id("textures/fx/swirl.png");
    static final ResourceLocation SMOKE = GravityFruitMod.id("textures/fx/smoke.png");

    private final PoseStack stack;
    private final MultiBufferSource buffers;

    Fx(PoseStack stack, MultiBufferSource buffers) {
        this.stack = stack;
        this.buffers = buffers;
    }

    static int count(int normal) {
        return Math.max(1, (int) (normal * GravityConfig.PARTICLE_DENSITY.get()));
    }

    /** Stable pseudo random value in [0,1) per particle index, so particles need no stored state. */
    static float rand(int index, int salt) {
        float value = Mth.sin(index * 127.1f + salt * 311.7f) * 43758.547f;
        return value - Mth.floor(value);
    }

    private VertexConsumer buffer(ResourceLocation texture, boolean glow) {
        return buffers.getBuffer(glow ? RenderType.eyes(texture) : RenderType.entityTranslucentEmissive(texture));
    }

    private static int fade(int rgb, float alpha) {
        float a = Mth.clamp(alpha, 0, 1);
        return (int) (((rgb >> 16) & 255) * a) << 16 | (int) (((rgb >> 8) & 255) * a) << 8 | (int) ((rgb & 255) * a);
    }

    private static void vertex(VertexConsumer c, PoseStack.Pose pose, float x, float y, float u, float v,
                               int rgb, int alpha) {
        c.vertex(pose.pose(), x, y, 0).color((rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255, alpha).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.normal(), 0, 1, 0).endVertex();
    }

    /** Square in the local XY plane, written with both windings. */
    private void quad(ResourceLocation texture, boolean glow, float size, int rgb, float alpha) {
        if (alpha <= 0.02f || size <= 0) return;
        int color = glow ? fade(rgb, alpha) : rgb;
        int a = glow ? 255 : (int) (255 * Math.min(1.0f, alpha));
        VertexConsumer c = buffer(texture, glow);
        PoseStack.Pose pose = stack.last();
        float s = size;
        vertex(c, pose, -s, -s, 0, 1, color, a);
        vertex(c, pose, s, -s, 1, 1, color, a);
        vertex(c, pose, s, s, 1, 0, color, a);
        vertex(c, pose, -s, s, 0, 0, color, a);
        vertex(c, pose, -s, s, 0, 0, color, a);
        vertex(c, pose, s, s, 1, 0, color, a);
        vertex(c, pose, s, -s, 1, 1, color, a);
        vertex(c, pose, -s, -s, 0, 1, color, a);
    }

    /** Camera facing sprite. */
    void sprite(ResourceLocation texture, boolean glow, double x, double y, double z, float size, float roll,
                int rgb, float alpha) {
        stack.pushPose();
        stack.translate(x, y, z);
        stack.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        stack.mulPose(Axis.ZP.rotationDegrees(roll));
        quad(texture, glow, size, rgb, alpha);
        stack.popPose();
    }

    /** Camera facing sprite pulled "toward" blocks closer to the camera, so it layers over a core. */
    void front(ResourceLocation texture, boolean glow, double x, double y, double z, float toward, float size,
               float roll, int rgb, float alpha) {
        Vector3f offset = new Vector3f(0, 0, -toward)
                .rotate(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        sprite(texture, glow, x + offset.x, y + offset.y, z + offset.z, size, roll, rgb, alpha);
    }

    /** Flat on the ground. */
    void decal(ResourceLocation texture, boolean glow, double y, float size, float spin, int rgb, float alpha) {
        stack.pushPose();
        stack.translate(0, y, 0);
        stack.mulPose(Axis.YP.rotationDegrees(spin));
        stack.mulPose(Axis.XP.rotationDegrees(90));
        quad(texture, glow, size, rgb, alpha);
        stack.popPose();
    }

    void sphere(boolean glow, float radius, float jagged, int rgb, float alpha) {
        if (alpha <= 0.02f || radius <= 0) return;
        CelestialMesh.sphere(buffer(WHITE, glow), stack, radius, jagged, glow ? fade(rgb, alpha) : rgb,
                glow ? 255 : (int) (255 * Math.min(1.0f, alpha)), false);
    }

    void dome(float radius, int rgb, float alpha) {
        if (alpha <= 0.02f || radius <= 0) return;
        CelestialMesh.sphere(buffer(WHITE, false), stack, radius, 0, rgb, (int) (255 * Math.min(1.0f, alpha)), true);
    }

    void cracks(float radius, float width, int rgb, int every) {
        CelestialMesh.edges(buffer(WHITE, false), stack, radius, width, rgb, every, false);
    }

    /** Curved blade; drawn twice (offset in height) so both faces show with culling. */
    void crescent(boolean glow, float radius, float width, int rgb, float alpha) {
        if (alpha <= 0.02f) return;
        int color = glow ? fade(rgb, alpha) : rgb;
        int a = glow ? 255 : (int) (255 * Math.min(1.0f, alpha));
        CelestialMesh.crescent(buffer(WHITE, glow), stack, radius, width, color, a);
        if (glow) {
            stack.pushPose();
            stack.mulPose(Axis.XP.rotationDegrees(180));
            CelestialMesh.crescent(buffer(WHITE, true), stack, radius, width, color, a);
            stack.popPose();
        }
    }

    /** Camera facing light streak from a to b, thin at both ends. */
    void streak(Vector3f a, Vector3f b, float width, int rgb, float alpha) {
        if (alpha <= 0.02f) return;
        Vector3f view = new Vector3f(0, 0, 1).rotate(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        Vector3f along = new Vector3f(b).sub(a);
        Vector3f side = new Vector3f(along).cross(view);
        if (side.lengthSquared() < 1.0E-6f) return;
        side.normalize().mul(width);
        Vector3f mid = new Vector3f(a).add(new Vector3f(along).mul(0.5f));
        VertexConsumer c = buffer(GLOW, true);
        PoseStack.Pose pose = stack.last();
        int color = fade(rgb, alpha);
        Vector3f[][] quads = {
                {a, new Vector3f(mid).add(side), b, new Vector3f(mid).sub(side)},
                {new Vector3f(mid).sub(side), b, new Vector3f(mid).add(side), a}};
        for (Vector3f[] quad : quads) {
            for (Vector3f p : quad) {
                // Sample the bright centre of the glow texture so the streak is solid.
                c.vertex(pose.pose(), p.x, p.y, p.z)
                        .color((color >> 16) & 255, (color >> 8) & 255, color & 255, 255).uv(0.5f, 0.5f)
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                        .normal(pose.normal(), 0, 1, 0).endVertex();
            }
        }
    }

    /** Latitude/longitude textured body. Solid = depth written rock; glow = additive layer on top of it. */
    void body(ResourceLocation texture, boolean glow, float radius, float jagged, float alpha) {
        if (radius <= 0 || alpha <= 0.02f) return;
        VertexConsumer c = buffers.getBuffer(glow ? RenderType.eyes(texture) : RenderType.entityCutoutNoCull(texture));
        PoseStack.Pose pose = stack.last();
        int shade = glow ? (int) (255 * Math.min(1.0f, alpha)) : 255;
        int lon = 32;
        int lat = 20;
        for (int j = 0; j < lat; j++) {
            for (int i = 0; i < lon; i++) {
                int[][] corners = {{i, j}, {i + 1, j}, {i + 1, j + 1}, {i, j + 1}};
                for (int k = 0; k < (glow ? 8 : 4); k++) {
                    int[] p = corners[k < 4 ? k : 7 - k];
                    float theta = Mth.PI * p[1] / lat;
                    float phi = Mth.TWO_PI * p[0] / lon;
                    float x = Mth.sin(theta) * Mth.cos(phi);
                    float y = Mth.cos(theta);
                    float z = Mth.sin(theta) * Mth.sin(phi);
                    // The seam and the poles must share one noise value or the surface tears.
                    int seed = p[1] == 0 || p[1] == lat ? p[1] * 97 : (p[0] % lon) + p[1] * 97;
                    float r = radius * (1 + jagged * (rand(seed, 7) - 0.5f));
                    c.vertex(pose.pose(), x * r, y * r, z * r).color(shade, shade, shade, 255)
                            .uv(p[0] / (float) lon, p[1] / (float) lat).overlayCoords(OverlayTexture.NO_OVERLAY)
                            .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), x, y, z).endVertex();
                }
            }
        }
    }

    void block(BlockState state, double x, double y, double z, float scale, float yaw, float tilt, int light) {
        stack.pushPose();
        stack.translate(x, y, z);
        stack.mulPose(Axis.YP.rotationDegrees(yaw));
        stack.mulPose(Axis.XP.rotationDegrees(tilt));
        stack.scale(scale, scale, scale);
        stack.translate(-0.5f, -0.5f, -0.5f);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, stack, buffers, light,
                OverlayTexture.NO_OVERLAY);
        stack.popPose();
    }
}
