package com.gravityfruit.mod.client;

import com.gravityfruit.mod.ability.AbilityType;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraftforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

public final class KeyBindings {
    public record Bind(AbilityType type, KeyMapping key) {}

    public static final Bind[] ALL = {
            bind(AbilityType.SINGULARITY, "z", GLFW.GLFW_KEY_Z),
            bind(AbilityType.ORBITAL, "x", GLFW.GLFW_KEY_X),
            bind(AbilityType.PRISON, "c", GLFW.GLFW_KEY_C),
            bind(AbilityType.ASTEROID, "v", GLFW.GLFW_KEY_V),
            bind(AbilityType.SHOOTING_STAR, "f", GLFW.GLFW_KEY_F)
    };

    private static Bind bind(AbilityType type, String name, int code) {
        return new Bind(type, new KeyMapping("key.gravityfruit." + name, KeyConflictContext.IN_GAME,
                InputConstants.Type.KEYSYM, code, "key.categories.gravityfruit"));
    }

    private KeyBindings() {}
}
