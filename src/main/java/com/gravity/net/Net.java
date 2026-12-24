package com.gravity.net;

import com.gravity.GravityMod;
import com.gravity.config.GravityConfig;
import com.gravity.data.PlayerData;
import com.gravity.skill.SkillManager;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;

public final class Net {
    public static final Identifier CAST = GravityMod.id("cast");
    public static final Identifier SYNC = GravityMod.id("sync");
    public static final Identifier ANIM = GravityMod.id("anim");

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(CAST, (server, player, handler, buf, sender) -> {
            int skill = buf.readByte();
            server.execute(() -> SkillManager.cast(player, skill));
        });
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> sync(handler.player));
    }

    public static void sync(ServerPlayerEntity p) {
        SkillManager.State s = SkillManager.state(p);
        int now = p.getServer().getTicks();
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeBoolean(PlayerData.has(p));
        buf.writeFloat(s.energy);
        buf.writeFloat(GravityConfig.INSTANCE.maxEnergy);
        buf.writeVarInt(now - s.lastHit > GravityConfig.INSTANCE.combo.duration ? 0 : s.combo);
        for (int i = 0; i < 5; i++) {
            buf.writeVarInt(Math.max(0, s.readyAt[i] - now));
            buf.writeVarInt(Math.max(1, SkillManager.config(i).cooldown));
        }
        buf.writeBoolean(now < s.castingUntil);
        ServerPlayNetworking.send(p, SYNC, buf);
    }

    public static void anim(ServerPlayerEntity p, int anim) {
        Set<ServerPlayerEntity> viewers = new HashSet<>(PlayerLookup.tracking(p));
        viewers.add(p);
        for (ServerPlayerEntity v : viewers) {
            PacketByteBuf buf = PacketByteBufs.create();
            buf.writeVarInt(p.getId());
            buf.writeByte(anim);
            ServerPlayNetworking.send(v, ANIM, buf);
        }
    }
}
