package com.gravityfruit.mod.network;

import com.gravityfruit.mod.GravityFruitMod;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            GravityFruitMod.id("main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void register() {
        CHANNEL.messageBuilder(CastAbilityC2SPacket.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CastAbilityC2SPacket::encode).decoder(CastAbilityC2SPacket::decode)
                .consumerMainThread(CastAbilityC2SPacket::handle).add();
        CHANNEL.messageBuilder(SyncGravityDataS2CPacket.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncGravityDataS2CPacket::encode).decoder(SyncGravityDataS2CPacket::decode)
                .consumerMainThread(SyncGravityDataS2CPacket::handle).add();
        CHANNEL.messageBuilder(CameraShakeS2CPacket.class, 2, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CameraShakeS2CPacket::encode).decoder(CameraShakeS2CPacket::decode)
                .consumerMainThread(CameraShakeS2CPacket::handle).add();
    }

    public static void send(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    private ModNetwork() {}
}
