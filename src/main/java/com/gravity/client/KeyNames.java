package com.gravity.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;

/** Tên phím đang gán, để HUD đúng cả sau khi đổi phím. */
final class KeyNames {
    static String of(int i) {
        String id = "key.gravity.skill" + (i + 1);
        for (KeyBinding k : MinecraftClient.getInstance().options.allKeys) {
            if (k.getTranslationKey().equals(id)) return k.getBoundKeyLocalizedText().getString();
        }
        return "?";
    }
}
