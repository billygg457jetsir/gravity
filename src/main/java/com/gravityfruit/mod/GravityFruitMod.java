package com.gravityfruit.mod;

import com.gravityfruit.mod.capability.IGravityData;
import com.gravityfruit.mod.config.GravityConfig;
import com.gravityfruit.mod.network.ModNetwork;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod(GravityFruitMod.MODID)
public class GravityFruitMod {
    public static final String MODID = "gravityfruit";

    public GravityFruitMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModRegistry.register(bus);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, GravityConfig.SERVER_SPEC);
        ModLoadingContext.get().registerConfig(ModConfig.Type.CLIENT, GravityConfig.CLIENT_SPEC);
        bus.addListener((RegisterCapabilitiesEvent event) -> event.register(IGravityData.class));
        ModNetwork.register();
    }

    public static ResourceLocation id(String path) {
        return new ResourceLocation(MODID, path);
    }
}
