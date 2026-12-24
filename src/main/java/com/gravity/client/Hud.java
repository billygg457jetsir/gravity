package com.gravity.client;

import com.gravity.GravityMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public final class Hud {
    private static final Identifier ICON = GravityMod.id("textures/item/gravity_fruit.png");
    private static final String[] NAMES = {"crush", "repel", "blackhole", "meteor", "shift"};

    /** Đặt ở mép trái giữa màn hình, tránh hotbar, thanh máu và chat. */
    public static void render(DrawContext ctx, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!ClientState.hasPower || mc.options.hudHidden || mc.options.debugEnabled) return;
        TextRenderer font = mc.textRenderer;
        int x = 4, y = Math.max(4, mc.getWindow().getScaledHeight() / 2 - 75);

        ctx.fill(x, y, x + 110, y + 116, 0xB0100018);
        ctx.fill(x, y, x + 2, y + 116, 0xFF9B30FF);
        ctx.drawTexture(ICON, x + 5, y + 3, 0, 0, 16, 16, 16, 16);
        ctx.drawTextWithShadow(font, Text.translatable("item.gravity.gravity_fruit"), x + 24, y + 7, 0xD59CFF);

        int bar = (int) (100 * Math.max(0, Math.min(1, ClientState.energy / Math.max(1, ClientState.maxEnergy))));
        ctx.fill(x + 6, y + 22, x + 106, y + 30, 0xFF2A1040);
        ctx.fill(x + 6, y + 22, x + 6 + bar, y + 30, 0xFFA64DFF);
        ctx.drawTextWithShadow(font, (int) ClientState.energy + "/" + (int) ClientState.maxEnergy, x + 36, y + 22, 0xFFFFFF);

        for (int i = 0; i < 5; i++) {
            int row = y + 34 + i * 13, left = ClientState.cooldown[i];
            if (left > 0) {
                int w = 100 * left / Math.max(1, ClientState.total[i]);
                ctx.fill(x + 6, row, x + 6 + Math.min(100, w), row + 11, 0x90552288);
            }
            String key = KeyNames.of(i);
            ctx.drawTextWithShadow(font, "[" + key + "]", x + 7, row + 2, 0xC080FF);
            ctx.drawTextWithShadow(font, Text.translatable("skill.gravity." + NAMES[i]), x + 28, row + 2,
                    left > 0 ? 0x888888 : 0xFFFFFF);
            if (left > 0) {
                ctx.drawTextWithShadow(font, String.valueOf((left + 19) / 20), x + 96, row + 2, 0xFFD080);
            }
        }
        String status = "M1 x" + ClientState.combo + (ClientState.casting ? "  *" : "");
        ctx.drawTextWithShadow(font, status, x + 7, y + 103, ClientState.combo == 5 ? 0xFF66FF : 0xC0A0E0);
    }
}
