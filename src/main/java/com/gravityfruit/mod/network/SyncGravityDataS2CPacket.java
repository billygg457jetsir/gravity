package com.gravityfruit.mod.network;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import com.gravityfruit.mod.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncGravityDataS2CPacket(boolean hasFruit, float meter, int stage, boolean flying, int[] cooldowns) {
    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(hasFruit);
        buf.writeFloat(meter);
        buf.writeByte(stage);
        buf.writeBoolean(flying);
        buf.writeVarIntArray(cooldowns);
    }

    public static SyncGravityDataS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncGravityDataS2CPacket(buf.readBoolean(), buf.readFloat(), buf.readByte(), buf.readBoolean(), buf.readVarIntArray());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        // ClientState holds plain values only, so loading it on a dedicated server is safe.
        context.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientState.apply(this)));
        context.get().setPacketHandled(true);
    }
}
