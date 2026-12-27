package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.ability.XTimeline;
import com.gravityfruit.mod.entity.SkillEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The small black hole above the head, pulling rocks up from the ground around the caster. */
final class XRenderer {
    private static final int PURPLE = 0x8A22FF;
    private static final int LILAC = 0xC98CFF;
    private static final int BLACK = 0x04000C;

    static void draw(Fx fx, PoseStack stack, SkillEntity skill, Entity owner, float age, float partialTick, int light) {
        if (owner == null) return;
        Vec3 offset = owner.getPosition(partialTick).subtract(skill.getPosition(partialTick));
        double height = owner.getBbHeight() + 1.1;
        float end = skill.charging() ? Float.MAX_VALUE : Math.max(skill.released(), XTimeline.MIN_FIRE);
        float close = age <= end ? 0 : Mth.clamp((age - end) / XTimeline.FADE, 0, 1);
        float size = Math.min(1.0f, age / XTimeline.OPEN) * (1 - close);
        if (size <= 0) return;
        // The hole flickers and dims as the barrage weakens.
        float power = XTimeline.power((int) age);

        stack.pushPose();
        stack.translate(offset.x, offset.y, offset.z);
        float y = (float) height;
        fx.sprite(Fx.GLOW, false, 0, y, 0, 1.15f * size, 0, BLACK, 1);
        fx.sprite(Fx.SWIRL, true, 0, y, 0, 1.35f * size, age * 22 * power, PURPLE, power);
        fx.sprite(Fx.RING, true, 0, y, 0, 0.8f * size * (1 + 0.08f * Mth.sin(age * 1.3f)), 0, LILAC, power);
        fx.front(Fx.GLOW, false, 0, y, 0, 0.2f, 0.55f * size, 0, BLACK, 1);
        fx.front(Fx.STAR, true, 0, y, 0, 0.25f, 0.4f * size, age * 4, 0xFFFFFF, 0.8f * power);

        if (age <= end) {
            for (int i = 0; i < Fx.count(14); i++) {
                float phase = age / 16 + Fx.rand(i, 401);
                float k = phase % 1;
                int seed = i + (int) phase * 29;
                float angle = Fx.rand(seed, 402) * Mth.TWO_PI + k * 3;
                float radius = (1.5f + 2.5f * Fx.rand(seed, 403)) * (1 - k);
                double x = Mth.cos(angle) * radius;
                double z = Mth.sin(angle) * radius;
                double rise = height * k * k;
                float scale = (0.18f + 0.22f * Fx.rand(seed, 404)) * (1 - 0.6f * k) * size;
                if (skill.flying()) {
                    stack.pushPose();
                    stack.translate(x, rise - 1.0 * (1 - k), z);
                    fx.body(BoulderFx.ROCK, false, scale, 0.4f, 1);
                    stack.popPose();
                } else {
                    fx.block(SkillRenderer.ground(skill.level(), owner.position(), x, z), x, rise, z, scale * 1.6f,
                            age * 9 + i * 40, age * 7 + i * 70, light);
                }
                fx.streak(new Vector3f((float) x, (float) rise, (float) z), new Vector3f((float) x * 0.7f,
                        (float) (rise + (height - rise) * 0.3), (float) z * 0.7f), 0.03f, LILAC, k * power);
            }
        }
        stack.popPose();
    }

    private XRenderer() {}
}
