package com.gravityfruit.mod.client;

import com.gravityfruit.mod.ability.Cooldown;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Blox Fruits style move list on the right side of the screen. */
public final class GravityHudOverlay {
    private static final int WIDTH = 108;
    private static final int TITLE = 18;
    private static final int ROW = 22;

    private record Move(String name, String key, Cooldown cooldown, int stage) {}

    private static final Move[] MOVES = {
            new Move("Gravity Push", "Z", Cooldown.Z, 0),
            new Move("Gravity Obeisance", "X", Cooldown.X, 1),
            new Move("Meteor Pitch", "C", Cooldown.C, 2),
            new Move("Meteors Rain", "V", Cooldown.V, 3),
            new Move("Boulder Flight", "F", Cooldown.F_FLY, 0)
    };

    public static final IGuiOverlay OVERLAY = (gui, graphics, partialTick, screenWidth, screenHeight) -> {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientState.hasFruit || Cinematic.active() || mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;
        Font font = mc.font;
        int height = 40 + TITLE + ROW * MOVES.length;
        int x = screenWidth - WIDTH - 6;
        int y = Math.max(4, (screenHeight - height) / 2);

        // Gravitational Force (purple) and Mastery (green) bars.
        graphics.drawCenteredString(font, "Gravitational Force", x + WIDTH / 2, y, 0xFFFFFFFF);
        bar(graphics, x, y + 10, 1.0f, 0xFF7A18E8, 0xFFB366FF);
        boolean max = ClientState.stage >= 3;
        graphics.drawCenteredString(font, max ? "Mastery 600 (MAX)" : "Mastery " + ClientState.stage * 200,
                x + WIDTH / 2, y + 20, 0xFFFFFFFF);
        bar(graphics, x, y + 30, ClientState.stage / 3.0f, 0xFF3F9B46, 0xFF7ED67F);

        int top = y + 40;
        graphics.fill(x, top, x + WIDTH, top + TITLE, 0xE0202226);
        graphics.pose().pushPose();
        graphics.pose().translate(x + WIDTH / 2.0f, top + 3, 0);
        graphics.pose().scale(1.5f, 1.5f, 1);
        graphics.drawCenteredString(font, "\u00a7lGRAVITY", 0, 0, 0xFFFFFFFF);
        graphics.pose().popPose();

        int rowY = top + TITLE;
        for (int i = 0; i < MOVES.length; i++, rowY += ROW) {
            Move move = MOVES[i];
            graphics.fill(x, rowY, x + WIDTH, rowY + ROW, 0xB02C2F34);
            if (i > 0) graphics.fill(x + 3, rowY, x + WIDTH - 3, rowY + 1, 0x80FFFFFF);

            boolean locked = ClientState.stage < move.stage();
            int left = ClientState.COOLDOWNS[move.cooldown().ordinal()];
            if (left > 0) {
                int shade = (int) (WIDTH * Mth.clamp(left / (float) Math.max(1, move.cooldown().ticks()), 0, 1));
                graphics.fill(x, rowY + 1, x + shade, rowY + ROW, 0x90000000);
            }
            int color = locked || left > 0 ? 0xFF8A8A8A : 0xFFFFFFFF;
            // Long names wrap onto two lines, like in Blox Fruits.
            var lines = font.split(net.minecraft.network.chat.Component.literal(move.name()), 74);
            int textY = rowY + (lines.size() > 1 ? 3 : 8);
            for (var line : lines) {
                graphics.drawString(font, line, x + 4, textY, color);
                textY += 9;
            }
            String status = locked ? "Mas. " + move.stage() : left > 0 ? Mth.ceil(left / 20.0f) + "s" : "Mas. 0";
            graphics.drawString(font, status, x + WIDTH - 4 - font.width(status), rowY + 3, color);
            String key = "[" + move.key() + "]";
            graphics.drawString(font, key, x + WIDTH - 4 - font.width(key), rowY + 12, color);
        }
    };

    private static void bar(GuiGraphics graphics, int x, int y, float fraction, int color, int shine) {
        graphics.fill(x - 1, y - 1, x + WIDTH + 1, y + 6, 0xFF000000);
        graphics.fill(x, y, x + WIDTH, y + 5, 0xFF1C1C22);
        int filled = (int) (WIDTH * Mth.clamp(fraction, 0, 1));
        graphics.fill(x, y, x + filled, y + 5, color);
        graphics.fill(x, y + 1, x + filled, y + 2, shine);
    }

    private GravityHudOverlay() {}
}
