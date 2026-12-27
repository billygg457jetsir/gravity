package com.gravityfruit.mod.network;

import com.gravityfruit.mod.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CameraShakeS2CPacket(float trauma, float decay, float roll, float fov) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeFloat(trauma);
        buf.writeFloat(decay);
        buf.writeFloat(roll);
        buf.writeFloat(fov);
    }

    public static CameraShakeS2CPacket decode(FriendlyByteBuf buf) {
        return new CameraShakeS2CPacket(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientState.shake(trauma, decay, roll, fov)));
        context.get().setPacketHandled(true);
    }
}
