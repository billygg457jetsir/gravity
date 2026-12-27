package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.GravityFruitMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The two Boulder Flight looks of the video (about 6:16 to 6:52): purple cracked rock and lava meteor. */
final class BoulderFx {
    static final ResourceLocation ROCK = GravityFruitMod.id("textures/fx/boulder.png");
    private static final ResourceLocation LAVA = GravityFruitMod.id("textures/fx/lava.png");
    private static final ResourceLocation LAVA_GLOW = GravityFruitMod.id("textures/fx/lava_glow.png");
    private static final int PURPLE = 0x8A22FF;
    private static final int LILAC = 0xC98CFF;
    private static final int FIRE = 0xFF5A14;
    private static final int YELLOW = 0xFFD060;

    /**
     * Draws a boulder centred on the current origin.
     *
     * @param heat 0 = purple rock, 1 = molten meteor
     * @param back unit vector pointing behind the flight, for dust and flames
     */
    static void boulder(Fx fx, PoseStack stack, float radius, float age, float heat, Vec3 back) {
        float cool = 1 - heat;
        // Halo sprites sit at the centre, so the solid rock hides their middle and only the rim shows.
        fx.sprite(Fx.GLOW, true, 0, 0, 0, radius * 1.75f, 0, PURPLE, cool);
        fx.sprite(Fx.RING, true, 0, 0, 0, radius * (1.22f + 0.03f * Mth.sin(age * 0.7f)), age * 3, LILAC, cool * 0.9f);
        fx.sprite(Fx.GLOW, true, 0, 0, 0, radius * 1.85f, 0, 0xFF1860, heat);
        fx.sprite(Fx.GLOW, true, 0, 0, 0, radius * 1.5f, 0, FIRE, heat);

        stack.pushPose();
        // Turns about the vertical axis only, so the rider's footing does not wobble.
        stack.mulPose(Axis.YP.rotationDegrees(age * 2.5f));
        fx.body(heat < 0.5f ? ROCK : LAVA, false, radius, 0.14f, 1);
        if (heat > 0) {
            fx.body(LAVA_GLOW, true, radius * 1.012f, 0.14f, heat * (0.8f + 0.2f * Mth.sin(age * 0.6f)));
        }
        stack.popPose();

        if (heat < 1) rockTrail(fx, radius, age, cool, back);
        if (heat > 0) flames(fx, radius, age, heat, back);
    }

    /** Small purple bubbles around the rock and grey dust falling behind it. */
    private static void rockTrail(Fx fx, float radius, float age, float alpha, Vec3 back) {
        for (int i = 0; i < 9; i++) {
            float angle = age * 0.07f * (i % 2 == 0 ? 1 : -1) + i * 2.39996f;
            float orbit = radius * (1.25f + 0.25f * Fx.rand(i, 501));
            float size = radius * (0.08f + 0.09f * Fx.rand(i, 502));
            double x = Mth.cos(angle) * orbit;
            double y = Mth.sin(angle * 1.4f + i) * radius * 0.7f;
            double z = Mth.sin(angle) * orbit;
            fx.sprite(Fx.RING, true, x, y, z, size * 1.4f, 0, LILAC, alpha);
            fx.sprite(Fx.GLOW, true, x, y, z, size * 2.0f, 0, PURPLE, alpha);
        }
        for (int i = 0; i < Fx.count(16); i++) {
            float k = (age * 0.05f + Fx.rand(i, 503)) % 1;
            double reach = radius * (0.6 + 2.6 * k);
            double x = back.x * reach + (Fx.rand(i, 504) - 0.5f) * radius;
            double y = back.y * reach - radius * 0.7 + (Fx.rand(i, 505) - 0.5f) * radius * 0.5;
            double z = back.z * reach + (Fx.rand(i, 506) - 0.5f) * radius;
            fx.sprite(Fx.SMOKE, false, x, y, z, radius * (0.25f + 0.5f * k), i * 41 + age * 3, 0x9A94A4,
                    alpha * 0.55f * (1 - k));
        }
    }

    /** Long tongues of fire from yellow to dark red, then black smoke. */
    private static void flames(Fx fx, float radius, float age, float alpha, Vec3 back) {
        for (int i = 0; i < Fx.count(48); i++) {
            float k = (age * 0.09f + Fx.rand(i, 511)) % 1;
            double reach = radius * (0.85 + 3.2 * k);
            double spread = radius * (0.9 - 0.4 * k);
            double x = back.x * reach + (Fx.rand(i, 512) - 0.5f) * spread * 2;
            double y = back.y * reach + (Fx.rand(i, 513) - 0.4f) * spread + radius * 0.5 * k;
            double z = back.z * reach + (Fx.rand(i, 514) - 0.5f) * spread * 2;
            int color = k < 0.25f ? YELLOW : k < 0.65f ? FIRE : 0xB01004;
            fx.sprite(Fx.SMOKE, true, x, y, z, radius * (0.55f - 0.3f * k), i * 57 + age * 9, color,
                    alpha * (1 - k));
            if (i % 4 == 0) {
                fx.sprite(Fx.SMOKE, false, x * 1.35, y * 1.35 + radius * 0.3, z * 1.35, radius * (0.3f + 0.5f * k),
                        i * 23, 0x1A0C0C, alpha * 0.6f * (1 - k));
            }
        }
        // Sparks streaking backwards.
        for (int i = 0; i < Fx.count(14); i++) {
            float k = (age * 0.07f + Fx.rand(i, 515)) % 1;
            Vector3f side = new Vector3f(Fx.rand(i, 516) - 0.5f, Fx.rand(i, 517) - 0.5f, Fx.rand(i, 518) - 0.5f)
                    .mul(radius * 2.2f);
            Vector3f from = back.scale(radius * (1 + 4 * k)).toVector3f().add(side);
            Vector3f to = back.scale(radius * (1.5 + 4 * k)).toVector3f().add(side);
            fx.streak(from, to, 0.06f, YELLOW, alpha * (1 - k));
        }
    }

    /** Purple flash with long light rays when the flight begins. */
    static void takeoff(Fx fx, float radius, float age) {
        float k = age / 16;
        if (k >= 1) return;
        fx.sprite(Fx.GLOW, true, 0, 0, 0, radius * (2 + 2 * k), 0, LILAC, 1 - k);
        fx.sprite(Fx.STAR, true, 0, 0, 0, radius * 2.6f * (1 - k), 45, 0xFFFFFF, 1 - k);
        for (int i = 0; i < 22; i++) {
            float y = Fx.rand(i, 521) * 1.6f - 0.3f;
            float angle = i * 2.39996f;
            Vector3f dir = new Vector3f(Mth.cos(angle), y, Mth.sin(angle)).normalize();
            float reach = radius * (3 + 3 * Fx.rand(i, 522)) * (0.4f + k);
            fx.streak(new Vector3f(dir).mul(radius), dir.mul(radius + reach), 0.16f, i % 3 == 0 ? LILAC : PURPLE,
                    1 - k);
        }
    }

    private BoulderFx() {}
}
