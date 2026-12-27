package com.gravityfruit.mod.network;

import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.AbilityType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Input with the aim at that moment. Meter and stage are context only; the server uses its own values. */
public record CastAbilityC2SPacket(AbilityType type, Action action, double aimX, double aimY, double aimZ,
                                   float yaw, float pitch, float meter, int stage) {
    public enum Action { PRESS, HOLD_TICK, RELEASE }

    public void encode(FriendlyByteBuf buf) {
        buf.writeEnum(type);
        buf.writeEnum(action);
        buf.writeDouble(aimX);
        buf.writeDouble(aimY);
        buf.writeDouble(aimZ);
        buf.writeFloat(yaw);
        buf.writeFloat(pitch);
        buf.writeFloat(meter);
        buf.writeByte(stage);
    }

    public static CastAbilityC2SPacket decode(FriendlyByteBuf buf) {
        return new CastAbilityC2SPacket(buf.readEnum(AbilityType.class), buf.readEnum(Action.class),
                buf.readDouble(), buf.readDouble(), buf.readDouble(),
                buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readByte());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> {
            ServerPlayer player = context.get().getSender();
            if (player == null || !Float.isFinite(yaw) || !Float.isFinite(pitch)) return;
            // Aim where the client was looking when the key changed.
            player.setYRot(Mth.wrapDegrees(yaw));
            player.setXRot(Mth.clamp(pitch, -90.0f, 90.0f));
            player.setYHeadRot(Mth.wrapDegrees(yaw));
            // HOLD_TICK only refreshes the aim; hold length is timed on the server.
            if (action != Action.HOLD_TICK) AbilityManager.handle(player, type, action == Action.PRESS);
        });
        context.get().setPacketHandled(true);
    }
}
