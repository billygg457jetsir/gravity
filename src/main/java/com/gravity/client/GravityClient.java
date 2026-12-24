package com.gravity.client;

import com.gravity.ModContent;
import com.gravity.net.Net;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.DefaultParticleType;
import org.lwjgl.glfw.GLFW;

public class GravityClient implements ClientModInitializer {
    private final KeyBinding[] keys = new KeyBinding[5];
    private final boolean[] down = new boolean[5];

    @Override
    public void onInitializeClient() {
        ModContent.CLIENT_HAS_POWER = () -> ClientState.hasPower;
        int[] defaults = {GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V, GLFW.GLFW_KEY_F};
        for (int i = 0; i < 5; i++) {
            keys[i] = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                    "key.gravity.skill" + (i + 1), InputUtil.Type.KEYSYM, defaults[i], "category.gravity"));
        }

        // START tick: chạy trước khi vanilla xử lý phím, để F không đổi tay khi đã có năng lực.
        ClientTickEvents.START_CLIENT_TICK.register(this::handleKeys);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!client.isPaused()) ClientState.tick();
        });

        ClientPlayNetworking.registerGlobalReceiver(Net.SYNC, (client, handler, buf, sender) -> {
            boolean has = buf.readBoolean();
            float energy = buf.readFloat(), max = buf.readFloat();
            int combo = buf.readVarInt();
            int[] cd = new int[5], total = new int[5];
            for (int i = 0; i < 5; i++) {
                cd[i] = buf.readVarInt();
                total[i] = buf.readVarInt();
            }
            boolean casting = buf.readBoolean();
            client.execute(() -> ClientState.sync(has, energy, max, combo, cd, total, casting));
        });
        ClientPlayNetworking.registerGlobalReceiver(Net.ANIM, (client, handler, buf, sender) -> {
            int entity = buf.readVarInt(), anim = buf.readByte();
            client.execute(() -> ClientState.play(entity, anim));
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ClientState.reset());

        HudRenderCallback.EVENT.register(Hud::render);
        EntityRendererRegistry.register(ModContent.METEOR, MeteorRenderer::new);

        particle(ModContent.ENERGY, 16, 0.14f, -0.01f, 0f);
        particle(ModContent.RING, 8, 0.22f, 0f, 0.2f);
        particle(ModContent.CORE, 6, 1.2f, 0f, -0.3f);
        particle(ModContent.ORB, 14, 0.35f, 0f, 0.1f);
        particle(ModContent.WAVE, 12, 0.5f, 0f, 0f);
        particle(ModContent.SHOCKWAVE, 14, 0.7f, 0f, 0f);
        particle(ModContent.TRAIL, 20, 0.6f, -0.02f, 0.15f);
        particle(ModContent.BLAST, 25, 0.8f, 0f, 0.1f);
        particle(ModContent.ROCK, 30, 0.2f, 0.9f, 0.4f);
        particle(ModContent.DISTORT, 18, 0.9f, 0f, -0.15f);
    }

    private static void particle(DefaultParticleType type, int age, float scale, float gravity, float spin) {
        ParticleFactoryRegistry.getInstance().register(type, sprites ->
                (effect, world, x, y, z, vx, vy, vz) ->
                        new GravityParticle(world, x, y, z, vx, vy, vz, sprites, age, scale, gravity, spin));
    }

    private void handleKeys(MinecraftClient client) {
        if (client.player == null) return;
        for (int i = 0; i < 5; i++) {
            InputUtil.Key bound = KeyBindingHelper.getBoundKeyOf(keys[i]);
            boolean pressed = bound.getCategory() == InputUtil.Type.KEYSYM && bound.getCode() >= 0
                    ? InputUtil.isKeyPressed(client.getWindow().getHandle(), bound.getCode())
                    : keys[i].isPressed();
            while (keys[i].wasPressed()) { /* bỏ hàng đợi; dùng cạnh lên bên dưới */ }
            boolean edge = pressed && !down[i];
            down[i] = pressed;
            if (!edge || client.currentScreen != null || !ClientState.hasPower) continue;
            if (keys[i].equals(client.options.swapHandsKey)) {
                while (client.options.swapHandsKey.wasPressed()) { /* chặn đổi tay */ }
            }
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeByte(i);
            ClientPlayNetworking.send(Net.CAST, buf);
        }
    }
}
