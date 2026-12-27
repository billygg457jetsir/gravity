package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.ability.VTimeline;
import com.gravityfruit.mod.entity.CataclysmEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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

import java.util.Iterator;

/** Portal, steered meteor, targeting marker and the whole sky sequence of the ultimate. */
public class CataclysmRenderer extends EntityRenderer<CataclysmEntity> {
    private static final ResourceLocation METEOR = GravityFruitMod.id("textures/fx/meteor.png");
    private static final ResourceLocation METEOR_GLOW = GravityFruitMod.id("textures/fx/meteor_glow.png");
    private static final ResourceLocation EARTH = GravityFruitMod.id("textures/fx/earth.png");
    private static final ResourceLocation MOON = GravityFruitMod.id("textures/fx/moon.png");

    private static final int PURPLE = 0x8A22FF;
    private static final int LILAC = 0xC98CFF;
    private static final int BLUE = 0x3048FF;
    private static final int FIRE = 0xFF5A14;
    private static final int YELLOW = 0xFFC860;
    private static final int BLACK = 0x07000F;

    public CataclysmRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(CataclysmEntity entity) {
        return METEOR;
    }

    @Override
    public boolean shouldRender(CataclysmEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(CataclysmEntity attack, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        Fx fx = new Fx(stack, buffers);
        float t = attack.phaseAge(partialTick);
        float age = attack.tickCount + partialTick;
        Vec3 target = attack.targetOffset();
        stack.pushPose();
        switch (attack.phase()) {
            case CataclysmEntity.CHARGING -> {
                float k = Math.min(1.0f, age / 30);
                marker(fx, stack, target, attack.radius() * k, age);
                stack.translate(0, 2.8, 0);
                fx.sprite(Fx.SWIRL, true, 0, 0, 0, 0.4f + 1.4f * k, age * 20, PURPLE, 1);
                fx.sprite(Fx.STAR, true, 0, 0, 0, 0.3f + k, 0, 0xFFFFFF, 1);
                fx.sprite(Fx.RING, true, 0, 0, 0, 3 * (1 - k) + 0.6f, 0, LILAC, k);
            }
            case CataclysmEntity.EXPLODING -> impact(fx, stack, attack, target, t, attack.radius(), light);
            case CataclysmEntity.CINEMATIC -> cinematic(fx, stack, attack, t, light);
            default -> flight(fx, stack, attack, t, age, partialTick, light);
        }
        stack.popPose();
        super.render(attack, yaw, partialTick, stack, buffers, light);
    }

    /** Ground indicator at the projected impact point. */
    private static void marker(Fx fx, PoseStack stack, Vec3 at, float radius, float age) {
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        fx.decal(Fx.RING, true, 0.12, radius, age * 4, PURPLE, 1);
        fx.decal(Fx.RING, true, 0.14, radius * 0.45f * (1 + 0.15f * Mth.sin(age * 0.5f)), -age * 7, LILAC, 1);
        fx.decal(Fx.SWIRL, true, 0.1, radius * 0.8f, age * 9, PURPLE, 0.55f);
        fx.decal(Fx.STAR, true, 0.16, 1.6f, age * 3, 0xFFFFFF, 0.9f);
        fx.streak(new Vector3f(0, 0, 0), new Vector3f(0, 9, 0), 0.25f, LILAC, 0.7f);
        stack.popPose();
    }

    /** Shadow that darkens and tightens as the body comes down. */
    private static void shadow(Fx fx, PoseStack stack, Vec3 at, float radius, float closeness) {
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        fx.decal(Fx.GLOW, false, 0.04, radius * (1.6f - 0.6f * closeness), 0, 0x000000, 0.35f + 0.6f * closeness);
        stack.popPose();
    }

    /** Flat vortex in the sky with tilted energy rings and lightning. */
    private static void portal(Fx fx, PoseStack stack, float radius, float age, float alpha) {
        if (alpha <= 0.02f || radius <= 0.1f) return;
        fx.decal(Fx.GLOW, false, 0, radius * 1.5f, 0, BLACK, alpha);
        fx.decal(Fx.SWIRL, true, -0.05, radius * 1.35f, age * 6, PURPLE, alpha);
        fx.decal(Fx.SWIRL, true, -0.1, radius * 0.9f, -age * 10, BLUE, alpha);
        fx.decal(Fx.GLOW, false, -0.15, radius * 0.6f, 0, BLACK, alpha);
        for (int i = 0; i < 3; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(age * (3 + i * 2) + i * 60));
            stack.mulPose(Axis.ZP.rotationDegrees(8 + i * 9));
            fx.decal(Fx.RING, true, -0.3 * i, radius * (1.15f + 0.25f * i), age * (i % 2 == 0 ? 5 : -5),
                    i == 1 ? BLUE : LILAC, alpha * 0.85f);
            stack.popPose();
        }
        for (int i = 0; i < Fx.count(8); i++) {
            int seed = i + (int) (age / 3) * 17;
            float angle = Fx.rand(seed, 1) * Mth.TWO_PI;
            Vector3f last = new Vector3f(Mth.cos(angle) * radius * 0.5f, 0, Mth.sin(angle) * radius * 0.5f);
            for (int s = 1; s <= 3; s++) {
                float r = radius * (0.5f + 0.35f * s);
                Vector3f next = new Vector3f(Mth.cos(angle + (Fx.rand(seed + s, 2) - 0.5f)) * r,
                        -Fx.rand(seed + s, 3) * 5, Mth.sin(angle + (Fx.rand(seed + s, 4) - 0.5f)) * r);
                fx.streak(last, next, 0.25f, LILAC, alpha);
                last = next;
            }
        }
    }

    /** Rocky body with molten cracks, energy halo and surface flames. */
    private static void meteorModel(Fx fx, PoseStack stack, float size, float age, float heat) {
        fx.sprite(Fx.GLOW, true, 0, 0, 0, size * 2.6f, 0, PURPLE, 0.75f);
        fx.sprite(Fx.GLOW, true, 0, 0, 0, size * 2.0f, 0, BLUE, 0.45f);
        stack.pushPose();
        stack.mulPose(Axis.XP.rotationDegrees(age * 6));
        stack.mulPose(Axis.ZP.rotationDegrees(age * 3.5f));
        fx.body(METEOR, false, size, 0.22f, 1);
        fx.body(METEOR_GLOW, true, size * 1.012f, 0.22f, 0.7f + 0.3f * Mth.sin(age * 0.5f));
        stack.popPose();
        for (int i = 0; i < Fx.count(28); i++) {
            float flicker = (age * 0.12f + Fx.rand(i, 5)) % 1;
            Vector3f dir = new Vector3f(Fx.rand(i, 6) - 0.5f, Fx.rand(i, 7) - 0.5f, Fx.rand(i, 8) - 0.5f).normalize();
            float r = size * (1.02f + flicker * 0.45f);
            fx.sprite(Fx.SMOKE, true, dir.x * r, dir.y * r, dir.z * r, size * 0.32f * (1 - flicker * 0.5f), i * 40,
                    i % 3 == 0 ? YELLOW : FIRE, heat * (1 - flicker));
        }
        for (int i = 0; i < Fx.count(14); i++) {
            float angle = age * 0.14f + i * 2.4f;
            float r = size * (1.4f + (i % 3) * 0.3f);
            fx.sprite(Fx.GLOW, true, Mth.cos(angle) * r, Mth.sin(angle * 1.6f + i) * size, Mth.sin(angle) * r,
                    size * 0.09f, 0, LILAC, 1);
        }
    }

    private void flight(Fx fx, PoseStack stack, CataclysmEntity attack, float t, float age, float partialTick, int light) {
        float size = attack.size();
        Vec3 previous = attack.previousMeteor == null ? attack.meteorOffset() : attack.previousMeteor;
        Vec3 current = attack.currentMeteor == null ? attack.meteorOffset() : attack.currentMeteor;
        Vec3 at = previous.lerp(current, partialTick);
        boolean emerging = attack.phase() == CataclysmEntity.EMERGING;
        float emerge = emerging ? Math.min(1.0f, t / CataclysmEntity.EMERGE_TICKS) : 1;
        Vec3 target = attack.targetOffset();

        marker(fx, stack, target, attack.radius(), age);
        float since = emerging ? t : CataclysmEntity.EMERGE_TICKS + t;
        if (since < 50) {
            fx.decal(Fx.GLOW, false, 0.04, 6, 0, 0x1C0C06, 1 - since / 50);
            SkillRenderer.slabs(fx, attack.level(), attack.position(), since, 4.5f, 16, 50, light);
            for (int i = 0; i < 3; i++) {
                float k = (since / 20 + i / 3.0f) % 1;
                fx.decal(Fx.RING, true, 0.2, 2 + 7 * k, 0, LILAC, 1 - k);
            }
        }
        stack.pushPose();
        stack.translate(target.x, target.y, target.z);
        for (int i = 0; i < 3; i++) {
            float k = (age / 18 + i / 3.0f) % 1;
            fx.decal(Fx.RING, true, 0.18, attack.radius() * (1 - k), 0, PURPLE, k);
        }
        fx.streak(new Vector3f(), new Vector3f(0, 16, 0), 0.5f, PURPLE, 0.8f);
        stack.popPose();
        float height = (float) Math.max(0, at.y - target.y);
        shadow(fx, stack, new Vec3(at.x, target.y, at.z), size * 2, 1 - Math.min(1.0f, height / 24));

        // The portal it came out of stays behind for a moment.
        float open = emerging ? Math.min(1.0f, t / 8) : 1 - Math.min(1.0f, (age - CataclysmEntity.EMERGE_TICKS) / 30);
        if (open > 0.02f && (emerging || attack.phase() == CataclysmEntity.STEERING)) {
            Vec3 door = emerging ? at : attack.trail.isEmpty() ? at : attack.trail.peekLast();
            stack.pushPose();
            stack.translate(door.x, door.y + size * 1.4, door.z);
            portal(fx, stack, size * 1.8f, age, open);
            stack.popPose();
        }

        // Smoke and flame trail along the flown path.
        int i = 0;
        for (Iterator<Vec3> it = attack.trail.iterator(); it.hasNext(); i++) {
            Vec3 p = it.next();
            float k = i / 28.0f;
            fx.sprite(Fx.SMOKE, false, p.x, p.y + k * 2, p.z, size * (0.7f + k), i * 47, 0x1A1018, 0.75f * (1 - k));
            if (i < 14) {
                fx.sprite(Fx.SMOKE, true, p.x, p.y + k, p.z, size * (0.9f - k), i * 63 + age * 5,
                        i < 6 ? YELLOW : FIRE, 0.85f * (1 - i / 14.0f));
            }
        }

        stack.pushPose();
        stack.translate(at.x, at.y + size * 1.4 * (1 - emerge), at.z);
        meteorModel(fx, stack, size * (0.25f + 0.75f * emerge), age, emerge);
        stack.popPose();

        // Fragments breaking off.
        Vec3 drift = previous.subtract(current);
        for (int f = 0; f < Fx.count(10); f++) {
            float life = (age + Fx.rand(f, 31) * 24) % 24;
            double spread = size * (0.8 + life * 0.08);
            double x = at.x + drift.x * life * 0.6 + (Fx.rand(f, 32) - 0.5) * spread * 2;
            double y = at.y + drift.y * life * 0.6 + (Fx.rand(f, 33) - 0.5) * spread - life * life * 0.008;
            double z = at.z + drift.z * life * 0.6 + (Fx.rand(f, 34) - 0.5) * spread * 2;
            fx.block((f % 3 == 0 ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE).defaultBlockState(), x, y, z,
                    emerge * size * 0.14f * (1 - life / 24), age * 9 + f * 40, age * 7 + f * 80,
                    f % 3 == 0 ? LightTexture.FULL_BRIGHT : light);
        }
    }

    private static void impact(Fx fx, PoseStack stack, CataclysmEntity attack, Vec3 target, float t,
                               float radius, int light) {
        Vec3 center = attack.position().add(target);
        float fade = 1 - Mth.clamp((t - 60) / 30, 0, 1);
        stack.pushPose();
        stack.translate(target.x, target.y, target.z);
        fx.decal(Fx.SMOKE, false, 0.05, radius * 1.1f, 0, 0x0C0506, fade);
        fx.decal(Fx.SMOKE, true, 0.07, radius * 0.8f, 40, 0xC01004, 1 - t / 60);
        for (int i = 0; i < 2; i++) {
            float since = t - i * 5;
            if (since >= 0) {
                fx.decal(Fx.RING, true, 0.2 + i * 0.1, radius * (0.3f + since / 9), 0,
                        i == 0 ? 0xFFF0D0 : LILAC, 1 - since / 20);
            }
        }
        SkillRenderer.explosion(fx, stack, t, radius);
        SkillRenderer.puffs(fx, t - 6, 80, 40, radius * 0.3f, radius * 1.4f, radius * 0.9f, radius * 0.18f,
                0x241418, false, 201);
        SkillRenderer.puffs(fx, t, 45, 40, 1, radius * 1.6f, radius * 0.7f, 0.5f, PURPLE, true, 202);
        stack.popPose();
        stack.pushPose();
        stack.translate(target.x, target.y, target.z);
        SkillRenderer.slabs(fx, attack.level(), center, t, radius * 0.8f, 28, CataclysmEntity.EXPLODE_TICKS, light);
        // Thrown rocks on ballistic arcs.
        for (int i = 0; i < Fx.count(36); i++) {
            float angle = Fx.rand(i, 41) * Mth.TWO_PI;
            float out = (0.2f + 0.5f * Fx.rand(i, 42)) * t * radius / 16;
            float y = (0.7f + Fx.rand(i, 43)) * t * 0.9f - 0.03f * t * t;
            if (y < 0) continue;
            fx.block((i % 4 == 0 ? Blocks.MAGMA_BLOCK : Blocks.COBBLESTONE).defaultBlockState(),
                    Mth.cos(angle) * out, y, Mth.sin(angle) * out, 0.3f + Fx.rand(i, 44) * 0.7f,
                    t * 12 + i * 30, t * 9 + i * 50, light);
        }
        stack.popPose();
    }

    private static void cinematic(Fx fx, PoseStack stack, CataclysmEntity attack, float t, int light) {
        Vec3 target = attack.targetOffset();
        Vec3 forward = attack.forward();
        Vec3 side = new Vec3(-forward.z, 0, forward.x);
        Vec3 hand = forward.scale(0.9).add(0, 1.25, 0);
        if (t < VTimeline.ORB) dome(fx, stack, t);
        if (t >= VTimeline.ORB && t < VTimeline.SPACE) {
            float k = (t - VTimeline.ORB) / (VTimeline.SPACE - VTimeline.ORB);
            orb(fx, stack, hand, 0.3f + 0.6f * k, t);
        }
        if (t >= VTimeline.SIDE && t < VTimeline.CRACK) {
            orb(fx, stack, hand, 0.85f, t);
            rings(fx, stack, hand, 1.8f, t);
        }
        if (t >= VTimeline.ARM && t < VTimeline.IMPACT) {
            Vec3 up = forward.scale(0.3).add(0, 2.5, 0);
            orb(fx, stack, up, 0.8f, t);
            rings(fx, stack, up, 1.6f, t);
        }
        boolean space = (t >= VTimeline.SPACE && t < VTimeline.SIDE) || (t >= VTimeline.CRACK && t < VTimeline.ARM);
        if (space && com.gravityfruit.mod.client.Cinematic.active()) space(fx, stack, forward, side, t, light);

        float after = t - VTimeline.IMPACT;
        if (after < 0) return;
        if (t < VTimeline.DARK) {
            impact(fx, stack, attack, target, after, attack.radius(), light);
            stack.pushPose();
            stack.translate(target.x, target.y, target.z);
            float fade = 1 - Mth.clamp((t - VTimeline.DARK + 20) / 20, 0, 1);
            fx.decal(Fx.SMOKE, true, 0.12, attack.radius() * 1.7f, t * 2, 0xFF2000, fade);
            fx.decal(Fx.SMOKE, true, 0.16, attack.radius() * 1.2f, -t * 3, YELLOW, fade);
            SkillRenderer.puffs(fx, after % 30, 30, 36, 1, attack.radius() * 1.3f, 7, 2.2f, FIRE, true, 301);
            stack.popPose();
        }
        if (t >= VTimeline.DARK - 20) {
            stack.pushPose();
            stack.translate(target.x, target.y, target.z);
            SkillRenderer.slabs(fx, attack.level(), attack.position().add(target), t - VTimeline.DARK + 20,
                    attack.radius() * 0.75f, 22, VTimeline.END - VTimeline.DARK + 20, light);
            stack.popPose();
        }
    }

    /** Opening: glass dome around the caster, spinning purple rings, black spikes and a light pillar. */
    private static void dome(Fx fx, PoseStack stack, float t) {
        float grow = Math.min(1.0f, t / 14);
        fx.decal(Fx.GLOW, false, 0.05, 11 * grow, 0, 0x14004A, 0.9f);
        fx.decal(Fx.SWIRL, true, 0.08, 10 * grow, t * 9, PURPLE, 1);
        for (int i = 0; i < 5; i++) {
            float radius = (2.5f + i * 2.2f) * grow;
            fx.decal(Fx.RING, true, 0.1 + i * 0.02, radius, t * (i % 2 == 0 ? 6 : -6), i % 2 == 0 ? LILAC : BLUE, 0.9f);
        }
        stack.pushPose();
        stack.translate(0, 1, 0);
        fx.dome(4.6f * grow, 0x8A86A8, 0.18f);
        fx.dome(3.2f * grow, 0x8A86A8, 0.14f);
        fx.sprite(Fx.GLOW, true, 0, 0.8, 0, 1.8f, 0, PURPLE, 1);
        stack.popPose();
        for (int i = 0; i < 10; i++) {
            float angle = Mth.TWO_PI * i / 10 + t * 0.03f;
            float r = 5 + 4 * Fx.rand(i, 302);
            float x = Mth.cos(angle) * r;
            float z = Mth.sin(angle) * r;
            float height = (2 + 4 * Fx.rand(i, 303)) * grow;
            fx.streak(new Vector3f(x, 0, z), new Vector3f(x * 1.08f, height, z * 1.08f), 0.3f, i % 3 == 0 ? LILAC : PURPLE, 0.9f);
        }
        if (t > 20) {
            fx.streak(new Vector3f(0, 0, 0), new Vector3f(0, 30, 0), 0.7f, 0xE8D8FF, Math.min(1, (t - 20) / 10));
        }
    }

    /** Black core, white four pointed star and a jagged purple ring. */
    private static void orb(Fx fx, PoseStack stack, Vec3 at, float size, float t) {
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        CRenderer.portal(fx, 0, size * 0.55f, t);
        for (int i = 0; i < 12; i++) {
            float angle = Mth.TWO_PI * i / 12 + t * 0.1f;
            float r = size * (1.5f + Fx.rand(i + (int) (t / 2), 304));
            fx.streak(new Vector3f(), new Vector3f(Mth.cos(angle) * r, Mth.sin(angle * 2 + i) * r * 0.6f,
                    Mth.sin(angle) * r), 0.04f, LILAC, 0.9f);
        }
        stack.popPose();
    }

    private static void rings(Fx fx, PoseStack stack, Vec3 at, float radius, float t) {
        for (int i = 0; i < 3; i++) {
            stack.pushPose();
            stack.translate(at.x, at.y, at.z);
            stack.mulPose(Axis.YP.rotationDegrees(t * (8 + i * 3) + i * 60));
            stack.mulPose(Axis.ZP.rotationDegrees(25 + i * 35));
            fx.decal(Fx.RING, true, 0, radius * (0.8f + i * 0.25f), t * 12, i == 1 ? BLUE : PURPLE, 0.95f);
            stack.popPose();
        }
    }

    /** Night sky high above the arena with the Earth on one side and the Moon on the other. */
    private static void space(Fx fx, PoseStack stack, Vec3 forward, Vec3 side, float t, int light) {
        stack.pushPose();
        stack.translate(CataclysmEntity.SPACE.x, CataclysmEntity.SPACE.y, CataclysmEntity.SPACE.z);
        fx.sphere(false, 48, 0, 0x04041A, 1);
        // Stars and speed lines stay behind the two bodies so their outlines stay clean.
        for (int i = 0; i < 90; i++) {
            float y = Fx.rand(i, 305) * 2 - 1;
            float flat = Mth.sqrt(Math.max(0, 1 - y * y));
            float angle = i * 2.39996f;
            Vector3f dir = new Vector3f(Mth.cos(angle) * flat, y, Mth.sin(angle) * flat);
            if (dir.dot(forward.toVector3f()) < 0.2f) continue;
            fx.sprite(Fx.GLOW, true, dir.x * 40, dir.y * 40, dir.z * 40, 0.25f + 0.3f * Fx.rand(i, 306), 0,
                    0xE8ECFF, 1);
            if (i % 5 == 0) {
                fx.streak(new Vector3f(dir).mul(30), dir.mul(42), 0.12f, PURPLE, 0.7f);
            }
        }
        boolean cracking = t >= VTimeline.CRACK && t < VTimeline.PLANET;
        boolean planet = t >= VTimeline.PLANET;
        if (!planet) {
            // The Moon, to the right of the shot; it is what breaks apart.
            Vec3 at = side.scale(7).add(0, 1.5, 0);
            stack.pushPose();
            stack.translate(at.x, at.y, at.z);
            if (cracking) {
                float k = (t - VTimeline.CRACK) / (VTimeline.PLANET - VTimeline.CRACK);
                fx.sprite(Fx.GLOW, true, 0, 0, 0, 5 + 14 * k, 0, 0xFFD8FF, 1);
                if (k < 0.35f) globe(fx, stack, MOON, forward, 3.4f, 0, 0xC8C8D8);
                for (int i = 0; i < Fx.count(34); i++) {
                    Vector3f dir = new Vector3f(Fx.rand(i, 307) - 0.5f, Fx.rand(i, 308) - 0.5f,
                            Fx.rand(i, 309) - 0.5f).normalize().mul(2.5f + k * 13);
                    fx.block((i % 2 == 0 ? Blocks.STONE : Blocks.ANDESITE).defaultBlockState(), dir.x, dir.y,
                            dir.z, 0.4f + 1.2f * Fx.rand(i, 310), t * 9 + i * 30, t * 6 + i * 50,
                            LightTexture.FULL_BRIGHT);
                }
            } else {
                globe(fx, stack, MOON, forward, 3.4f, (t - VTimeline.SPACE) * 0.4f, 0xC8C8D8);
            }
            stack.popPose();
        }
        // The Earth: beside the Moon first, then sweeping across the frame.
        float k = planet ? (t - VTimeline.PLANET) / (VTimeline.ARM - VTimeline.PLANET) : 0;
        Vec3 at = planet ? side.scale(-9 + 16 * k).add(forward.scale(4 - 8 * k)) : side.scale(-7).add(0, -1, 0);
        stack.pushPose();
        stack.translate(at.x, at.y, at.z);
        // Longitude 106 East (Asia) faces the camera and turns slowly.
        globe(fx, stack, EARTH, forward, planet ? 6.5f + k : 6.0f, (t - VTimeline.PLANET) * 0.6f + 8, 0x4FA8FF);
        stack.popPose();
        stack.popPose();
    }

    private static void globe(Fx fx, PoseStack stack, ResourceLocation texture, Vec3 forward, float size,
                              float turn, int halo) {
        fx.sprite(Fx.GLOW, true, 0, 0, 0, size * 1.45f, 0, halo, 0.75f);
        stack.pushPose();
        float facing = (float) (Mth.atan2(-forward.z, -forward.x) * Mth.RAD_TO_DEG);
        stack.mulPose(Axis.YP.rotationDegrees(180 - 106 - facing + turn));
        fx.body(texture, false, size, 0, 1);
        stack.popPose();
    }
}
