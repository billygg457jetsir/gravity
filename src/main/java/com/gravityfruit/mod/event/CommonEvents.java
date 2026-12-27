package com.gravityfruit.mod.event;

import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.ability.AbilityManager;
import com.gravityfruit.mod.ability.Scheduler;
import com.gravityfruit.mod.capability.GravityDataProvider;
import com.gravityfruit.mod.capability.IGravityData;
import com.gravityfruit.mod.command.GravityCommand;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GravityFruitMod.MODID)
public final class CommonEvents {
    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            GravityDataProvider provider = new GravityDataProvider();
            event.addCapability(GravityFruitMod.id("gravity_data"), provider);
            event.addListener(provider::invalidate);
        }
    }

    @SubscribeEvent
    public static void playerClone(PlayerEvent.Clone event) {
        Player original = event.getOriginal();
        original.reviveCaps();
        IGravityData from = GravityDataProvider.get(original);
        IGravityData to = GravityDataProvider.get(event.getEntity());
        // Forge does not copy capabilities: needed after death and when returning from the End.
        if (from != null && to != null) {
            to.copyFrom(from);
            if (event.isWasDeath()) to.setLastFlightEndTick(-100000);
        }
        original.invalidateCaps();
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IGravityData data = GravityDataProvider.get(player);
            if (data != null) AbilityManager.restoreAbilities(player, data);
            AbilityManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) AbilityManager.sync(player);
    }

    @SubscribeEvent
    public static void changedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AbilityManager.cancel(player);
            AbilityManager.sync(player);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) AbilityManager.forget(player);
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player) {
            AbilityManager.tick(player);
        }
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END) Scheduler.tick();
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        Scheduler.clear();
        AbilityManager.clear();
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && AbilityManager.isFlying(player)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent event) {
        GravityCommand.register(event.getDispatcher());
    }

    private CommonEvents() {}
}
