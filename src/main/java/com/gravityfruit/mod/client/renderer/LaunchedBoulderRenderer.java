package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.entity.MeteorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** The boulder thrown by F is drawn as the molten meteor; other meteors keep their old renderer. */
public class LaunchedBoulderRenderer extends EntityRenderer<MeteorEntity> {
    private final GravityRenderers.Meteor others;

    public LaunchedBoulderRenderer(EntityRendererProvider.Context context) {
        super(context);
        others = new GravityRenderers.Meteor(context);
    }

    @Override
    public ResourceLocation getTextureLocation(MeteorEntity entity) {
        return Fx.WHITE;
    }

    @Override
    public boolean shouldRender(MeteorEntity entity, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(MeteorEntity meteor, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        if (meteor.getVariant() != MeteorEntity.LAUNCH) {
            others.render(meteor, yaw, partialTick, stack, buffers, light);
            return;
        }
        Vec3 motion = meteor.getDeltaMovement();
        Vec3 back = motion.lengthSqr() < 1.0E-4 ? new Vec3(0, 1, 0) : motion.normalize().scale(-1);
        BoulderFx.boulder(new Fx(stack, buffers), stack, MeteorEntity.sizeOf(MeteorEntity.LAUNCH),
                meteor.tickCount + partialTick, 1, back);
        super.render(meteor, yaw, partialTick, stack, buffers, light);
    }
}
