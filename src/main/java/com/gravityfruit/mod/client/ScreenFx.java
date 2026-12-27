package com.gravityfruit.mod.client;

import com.gravityfruit.mod.ability.CTimeline;
import com.gravityfruit.mod.ability.VTimeline;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.entity.VortexEntity;
import com.gravityfruit.mod.entity.CataclysmEntity;
import com.gravityfruit.mod.entity.SkillEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Full screen tints of the video: purple flash, black and white impact frames, darkened sky. */
public final class ScreenFx {
    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity.distanceToSqr(mc.player) > 96 * 96) continue;
            if (entity instanceof SkillEntity skill && skill.getVariant() == SkillEntity.Z && !skill.charging()) {
                float t = skill.tickCount + partialTick - skill.released();
                if (GravityConfig.SCREEN_FLASH.get()) tint(graphics, width, height, 0xE8C8FF, 0.6f * (1 - t / 6));
            } else if (entity instanceof VortexEntity c && GravityConfig.SCREEN_FLASH.get()) {
                float age = c.tickCount + partialTick;
                if (c.getVariant() == VortexEntity.TAP) {
                    if (age >= CTimeline.TAP_INK && age < CTimeline.TAP_FLY) tint(graphics, width, height, 0x06000E, 0.55f);
                    float after = age - CTimeline.TAP_IMPACT;
                    if (after >= 0) tint(graphics, width, height, 0xF4ECFF, 0.6f * (1 - after / 6));
                } else {
                    float after = age - CTimeline.IMPACT;
                    if (after >= 0) tint(graphics, width, height, 0xE83808, 0.6f * (1 - after / 20));
                }
            } else if (entity instanceof CataclysmEntity attack) {
                attack(graphics, mc, attack, partialTick, width, height);
            }
        }
        if (Cinematic.active()) {
            int bar = height / 10;
            graphics.fill(0, 0, width, bar, 0xFF000000);
            graphics.fill(0, height - bar, width, height, 0xFF000000);
            graphics.drawString(mc.font, "Sneak: skip", width - 70, height - bar / 2 - 4, 0x80FFFFFF);
        }
    };

    private static void attack(GuiGraphics graphics, Minecraft mc, CataclysmEntity attack, float partialTick,
                               int width, int height) {
        float t = attack.phaseAge(partialTick);
        boolean flash = GravityConfig.SCREEN_FLASH.get();
        if (attack.phase() == CataclysmEntity.EXPLODING) {
            if (flash) tint(graphics, width, height, 0xFFF2DC, 0.7f * (1 - t / 8));
        } else if (attack.cinematic()) {
            boolean night = (t >= VTimeline.ORB && t < VTimeline.SPACE) || (t >= VTimeline.SIDE && t < VTimeline.CRACK)
                    || (t >= VTimeline.ARM && t < VTimeline.IMPACT);
            if (night) tint(graphics, width, height, 0x05001A, 0.35f);
            if (t >= VTimeline.DARK && t < VTimeline.RETURN) {
                tint(graphics, width, height, 0x000000, 0.7f * (1 - Mth.clamp((t - VTimeline.RETURN + 20) / 20, 0, 1)));
            }
            if (flash) {
                if (t >= VTimeline.FLASH1 && t < VTimeline.ORB + 6) {
                    tint(graphics, width, height, 0xF4F0FF, 1 - Math.abs(t - VTimeline.ORB + 2) / 10);
                }
                float after = t - VTimeline.IMPACT;
                if (after >= 0) tint(graphics, width, height, 0xFFE4F6, 1 - after / 14);
            }
        }
    }

    private static void tint(GuiGraphics graphics, int width, int height, int rgb, float alpha) {
        if (alpha > 0.02f) graphics.fill(0, 0, width, height, (int) (255 * Math.min(1, alpha)) << 24 | rgb);
    }

    private ScreenFx() {}
}
