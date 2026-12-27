package com.gravityfruit.mod.client.renderer;

import com.gravityfruit.mod.entity.GravityShardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** A tumbling rock with a purple streak; slower rocks leave a shorter, dimmer one. */
public class ShardRenderer extends EntityRenderer<GravityShardEntity> {
    public ShardRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(GravityShardEntity entity) {
        return Fx.WHITE;
    }

    @Override
    public void render(GravityShardEntity shard, float yaw, float partialTick, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        Fx fx = new Fx(stack, buffers);
        float age = shard.tickCount + partialTick;
        Vec3 velocity = shard.velocity();
        Vector3f tail = velocity.toVector3f().mul(-Math.min(age, 1.6f));
        fx.streak(new Vector3f(), tail, 0.14f, 0x8A22FF, (float) Math.min(1.0, velocity.length() / 2.0));
        if (shard.material() < 0) {
            fx.sprite(Fx.GLOW, true, 0, 0, 0, 0.65f, 0, 0x8A22FF, 1);
            fx.body(BoulderFx.ROCK, false, 0.32f, 0.4f, 1);
        } else {
            fx.block(Block.stateById(shard.material()), 0, 0, 0, 0.45f, age * 31 + shard.getId() * 47,
                    age * 23 + shard.getId() * 71, light);
        }
        super.render(shard, yaw, partialTick, stack, buffers, light);
    }
}
