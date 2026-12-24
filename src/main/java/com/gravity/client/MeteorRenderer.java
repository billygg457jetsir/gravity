package com.gravity.client;

import com.gravity.entity.MeteorEntity;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

public class MeteorRenderer extends EntityRenderer<MeteorEntity> {
    public MeteorRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(MeteorEntity e, float yaw, float tickDelta, MatrixStack m, VertexConsumerProvider v, int light) {
        m.push();
        m.translate(0, 1.25, 0);
        float spin = (e.age + tickDelta) * 9f;
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(spin));
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(spin * 0.7f));
        m.scale(2.5f, 2.5f, 2.5f);
        m.translate(-0.5, -0.5, -0.5);
        MinecraftClient.getInstance().getBlockRenderManager().renderBlockAsEntity(
                Blocks.MAGMA_BLOCK.getDefaultState(), m, v, light, OverlayTexture.DEFAULT_UV);
        m.pop();
        super.render(e, yaw, tickDelta, m, v, light);
    }

    @Override
    public Identifier getTexture(MeteorEntity e) {
        return PlayerScreenHandler.BLOCK_ATLAS_TEXTURE;
    }
}
