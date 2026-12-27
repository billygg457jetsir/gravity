package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.entity.GravityAuraEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The boulder under the flying player's feet. After a few seconds it heats into a molten meteor. */
public class FlightRenderer extends EntityRenderer<GravityAuraEntity> {
    private static final float RADIUS = 1.6f;
    /** Ticks. The video shows both looks but not what switches them: this timing is a guess. */
    private static final float HEAT_START = 60;
    private static final float HEAT_TIME = 20;

    public FlightRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(GravityAuraEntity entity) {
        return Fx.WHITE;
    }

    @Override
    public boolean shouldRender(GravityAuraEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(GravityAuraEntity aura, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        Entity owner = aura.clientOwner();
        if (owner == null) return;
        float age = aura.tickCount + partialTick;
        float heat = Mth.clamp((age - HEAT_START) / HEAT_TIME, 0, 1);
        Fx fx = new Fx(stack, buffers);
        stack.pushPose();
        Vec3 offset = owner.getPosition(partialTick).subtract(aura.getPosition(partialTick));
        // The top of the boulder is at the rider's feet.
        stack.translate(offset.x, offset.y - RADIUS * 1.02, offset.z);
        float grow = Math.min(1.0f, 0.3f + age / 8);
        BoulderFx.boulder(fx, stack, RADIUS * grow, age, heat, owner.getViewVector(partialTick).scale(-1));
        BoulderFx.takeoff(fx, RADIUS, age);
        stack.popPose();
        super.render(aura, yaw, partialTick, stack, buffers, light);
    }
}
