package com.gravityfruit.mod.client;

import com.gravityfruit.mod.entity.FracturedMoonEntity;
import net.minecraft.world.entity.Entity;
import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.ability.AbilityType;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.network.CastAbilityC2SPacket;
import com.gravityfruit.mod.network.ModNetwork;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GravityFruitMod.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static final boolean[] HELD = new boolean[KeyBindings.ALL.length];
    private static boolean m1Held;

    private static void send(AbilityType type, boolean pressed) {
        send(type, pressed ? CastAbilityC2SPacket.Action.PRESS : CastAbilityC2SPacket.Action.RELEASE);
    }

    private static void send(AbilityType type, CastAbilityC2SPacket.Action action) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) return;
        Vec3 aim = player.getLookAngle();
        ModNetwork.CHANNEL.sendToServer(new CastAbilityC2SPacket(type, action, aim.x, aim.y, aim.z,
                player.getYRot(), player.getXRot(), ClientState.meter, ClientState.stage));
    }

    @SubscribeEvent
    public static void clientTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (event.phase == TickEvent.Phase.END) {
            if (!mc.isPaused()) ClientState.tick();
            boolean moon = false;
            if (mc.level != null) {
                for (Entity entity : mc.level.entitiesForRendering()) {
                    if (entity instanceof FracturedMoonEntity) moon = true;
                }
            }
            ClientState.moonNight = moon;
            return;
        }
        for (int i = 0; i < KeyBindings.ALL.length; i++) {
            KeyBindings.Bind bind = KeyBindings.ALL[i];
            KeyMapping key = bind.key();
            boolean clicked = false;
            while (key.consumeClick()) clicked = true;
            if (!ClientState.hasFruit) {
                HELD[i] = false;
                continue;
            }
            boolean down = mc.screen == null && key.isDown();
            if (!HELD[i] && (down || clicked) && mc.screen == null) {
                send(bind.type(), true);
                HELD[i] = true;
            }
            if (HELD[i] && !down) {
                send(bind.type(), false);
                HELD[i] = false;
            }
            if (HELD[i] && ClientState.time % 2 == 0) send(bind.type(), CastAbilityC2SPacket.Action.HOLD_TICK);
        }
        if (ClientState.hasFruit) {
            // F would otherwise also swap hands. This runs before vanilla reads its key clicks.
            for (KeyBindings.Bind bind : KeyBindings.ALL) {
                if (mc.options.keySwapOffhand.getKey().equals(bind.key().getKey())) {
                    while (mc.options.keySwapOffhand.consumeClick()) {
                        // swallowed on purpose
                    }
                }
            }
        }
        if (m1Held && (mc.screen != null || !mc.options.keyAttack.isDown())) {
            send(AbilityType.M1, false);
            m1Held = false;
        }
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !ClientState.hasFruit || player.isSpectator()) return;
        boolean freeHand = player.getMainHandItem().isEmpty() || player.getMainHandItem().is(ModRegistry.GRAVITY_FRUIT.get());
        // Sneak to punch and mine like normal.
        if (!m1Held && (!freeHand || player.isShiftKeyDown())) return;
        event.setCanceled(true);
        event.setSwingHand(!m1Held);
        if (!m1Held) {
            send(AbilityType.M1, true);
            m1Held = true;
        }
    }

    @SubscribeEvent
    public static void flight(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !event.side.isClient() || !ClientState.flying) return;
        if (event.player != Minecraft.getInstance().player) return;
        event.player.getAbilities().flying = false;
        Vec3 target = event.player.getLookAngle().scale(GravityConfig.STAR_FLIGHT_SPEED.get());
        // Eases into the new direction, so the boulder feels heavy.
        event.player.setDeltaMovement(event.player.getDeltaMovement().lerp(target, 0.25));
        event.player.fallDistance = 0;
    }

    @SubscribeEvent
    public static void camera(ViewportEvent.ComputeCameraAngles event) {
        if (ClientState.trauma <= 0) return;
        float scale = GravityConfig.SHAKE_SCALE.get().floatValue();
        float time = ClientState.time + (float) event.getPartialTick();
        float power = ClientState.trauma * ClientState.trauma * scale;
        event.setYaw(event.getYaw() + Mth.sin(time * 2.9f) * power * 2.0f);
        event.setPitch(event.getPitch() + Mth.cos(time * 3.7f) * power * 2.0f);
        event.setRoll(event.getRoll() + Mth.sin(time * 2.1f) * ClientState.trauma * ClientState.shakeRoll * scale);
    }

    @SubscribeEvent
    public static void fov(ViewportEvent.ComputeFov event) {
        if (ClientState.trauma > 0) event.setFOV(event.getFOV() + ClientState.shakeFov * ClientState.trauma);
    }

    /** Cataclysm atmosphere: the fog turns to moonlit night while the fractured moon exists. */
    @SubscribeEvent
    public static void fog(ViewportEvent.ComputeFogColor event) {
        if (!ClientState.moonNight) return;
        event.setRed(0.02f);
        event.setGreen(0.02f);
        event.setBlue(0.09f);
    }

    @SubscribeEvent
    public static void loggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientState.reset();
        m1Held = false;
        java.util.Arrays.fill(HELD, false);
    }

    private ClientForgeEvents() {}
}
