package com.gravityfruit.mod.client;

import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.client.particle.MeteorTrailParticle;
import com.gravityfruit.mod.client.particle.GravityRingParticle;
import com.gravityfruit.mod.client.particle.SingularityParticle;
import com.gravityfruit.mod.client.renderer.CRenderer;
import com.gravityfruit.mod.client.renderer.M1Renderer;
import com.gravityfruit.mod.client.renderer.GravityRenderers;
import com.gravityfruit.mod.client.renderer.SkillRenderer;
import com.gravityfruit.mod.client.renderer.ShardRenderer;
import com.gravityfruit.mod.client.renderer.FlightRenderer;
import com.gravityfruit.mod.client.renderer.LaunchedBoulderRenderer;
import com.gravityfruit.mod.client.renderer.CataclysmRenderer;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GravityFruitMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientModEvents {
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModRegistry.M1.get(), M1Renderer::new);
        event.registerEntityRenderer(ModRegistry.SKILL.get(), SkillRenderer::new);
        event.registerEntityRenderer(ModRegistry.SHARD.get(), ShardRenderer::new);
        event.registerEntityRenderer(ModRegistry.VORTEX.get(), CRenderer::new);
        event.registerEntityRenderer(ModRegistry.CATACLYSM.get(), CataclysmRenderer::new);
        event.registerEntityRenderer(ModRegistry.SINGULARITY.get(), GravityRenderers.Singularity::new);
        event.registerEntityRenderer(ModRegistry.BOULDER.get(), GravityRenderers.Boulder::new);
        event.registerEntityRenderer(ModRegistry.AURA.get(), FlightRenderer::new);
        event.registerEntityRenderer(ModRegistry.METEOR.get(), LaunchedBoulderRenderer::new);
        event.registerEntityRenderer(ModRegistry.MOON.get(), GravityRenderers.Moon::new);
        event.registerEntityRenderer(ModRegistry.DOME.get(), GravityRenderers.Dome::new);
    }

    @SubscribeEvent
    public static void particles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModRegistry.SINGULARITY_PARTICLE.get(), SingularityParticle.Provider::new);
        event.registerSpriteSet(ModRegistry.RING_PARTICLE.get(), GravityRingParticle.Provider::new);
        event.registerSpriteSet(ModRegistry.TRAIL_PARTICLE.get(), MeteorTrailParticle.Provider::new);
    }

    @SubscribeEvent
    public static void overlays(RegisterGuiOverlaysEvent event) {
        event.registerBelowAll("screen_fx", ScreenFx.OVERLAY);
        event.registerAboveAll("force_bar", GravityHudOverlay.OVERLAY);
    }

    @SubscribeEvent
    public static void keys(RegisterKeyMappingsEvent event) {
        for (KeyBindings.Bind bind : KeyBindings.ALL) {
            event.register(bind.key());
        }
    }

    private ClientModEvents() {}
}
