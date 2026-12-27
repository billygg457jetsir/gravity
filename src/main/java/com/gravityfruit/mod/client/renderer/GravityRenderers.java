package com.gravityfruit.mod.client.renderer;

import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.RenderShape;
import org.joml.Vector3f;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.state.BlockState;
import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.entity.FracturedMoonEntity;
import com.gravityfruit.mod.entity.MeteorEntity;
import com.gravityfruit.mod.entity.OrbitalBoulderEntity;
import com.gravityfruit.mod.entity.OwnedEntity;
import com.gravityfruit.mod.entity.PrisonDomeEntity;
import com.gravityfruit.mod.entity.SingularityEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public final class GravityRenderers {
    private static final ResourceLocation WHITE = GravityFruitMod.id("textures/entity/white.png");
    private static final int MAGENTA = 0xFF2A85;
    private static final int PURPLE = 0x7B1FA2;
    private static final int ROCK = 0x5A4568;

    public abstract static class Base<T extends OwnedEntity> extends EntityRenderer<T> {
        protected Base(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public ResourceLocation getTextureLocation(T entity) {
            return WHITE;
        }

        @Override
        public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
            return true;
        }

        @Override
        public void render(T entity, float yaw, float partialTick, PoseStack stack, MultiBufferSource buffers, int light) {
            stack.pushPose();
            draw(entity, entity.tickCount + partialTick, partialTick, stack,
                    buffers.getBuffer(RenderType.entityTranslucentEmissive(WHITE)));
            stack.popPose();
        }

        protected abstract void draw(T entity, float age, float partialTick, PoseStack stack, VertexConsumer consumer);
    }

    /** A core, a soft halo and two tilted spinning rings. */
    private static void body(PoseStack stack, VertexConsumer consumer, float radius, float jagged, int core,
                             float age, boolean rings) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(age * 6));
        stack.mulPose(Axis.XP.rotationDegrees(age * 3));
        CelestialMesh.sphere(consumer, stack, radius, jagged, core, 255, false);
        CelestialMesh.sphere(consumer, stack, radius * 1.25f, 0, PURPLE, 60, false);
        stack.popPose();
        if (!rings) return;
        for (int i = 0; i < 2; i++) {
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(age * (i == 0 ? 9 : -7)));
            stack.mulPose(Axis.ZP.rotationDegrees(i == 0 ? 25 : -40));
            CelestialMesh.ring(consumer, stack, radius * (1.5f + i * 0.35f), radius * (1.65f + i * 0.35f), MAGENTA, 190);
            stack.popPose();
        }
    }

    public static class Singularity extends Base<SingularityEntity> {
        public Singularity(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(SingularityEntity entity, float age, float partialTick, PoseStack stack, VertexConsumer consumer) {
            float size = Math.min(1.0f, age / 8) * (1.1f + 0.15f * Mth.sin(age));
            body(stack, consumer, size, 0, 0x08000E, age, true);
        }
    }

    public static class Boulder extends Base<OrbitalBoulderEntity> {
        public Boulder(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(OrbitalBoulderEntity entity, float age, float partialTick, PoseStack stack, VertexConsumer consumer) {
            boolean shard = entity.getVariant() == OrbitalBoulderEntity.SHARD;
            stack.translate(0, 0.3, 0);
            body(stack, consumer, shard ? 0.22f : 0.45f, 0.5f, shard ? MAGENTA : ROCK, age * 3, false);
        }
    }

    public static class Meteor extends Base<MeteorEntity> {
        public Meteor(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(MeteorEntity entity, float age, float partialTick, PoseStack stack, VertexConsumer consumer) {
            float size = MeteorEntity.sizeOf(entity.getVariant());
            body(stack, consumer, size, 0.35f, ROCK, age, false);
            // Purple-hot core shell and flame halo.
            CelestialMesh.sphere(consumer, stack, size * 1.08f, 0, MAGENTA, 70, false);
            CelestialMesh.sphere(consumer, stack, size * 1.5f, 0, 0xFF6A2A, 40, false);
        }
    }

    public static class Moon extends Base<FracturedMoonEntity> {
        public Moon(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(FracturedMoonEntity entity, float age, float partialTick, PoseStack stack, VertexConsumer consumer) {
            if (age < FracturedMoonEntity.FRACTURE_TICK) {
                body(stack, consumer, 6.0f, 0.12f, 0xB7A9C9, age * 0.3f, true);
                if (age > 9) CelestialMesh.edges(consumer, stack, 6.45f, 0.18f, MAGENTA, 3, false);
                return;
            }
            float since = age - FracturedMoonEntity.FRACTURE_TICK;
            int remaining = FracturedMoonEntity.SHARDS - 1 - (int) (since / FracturedMoonEntity.SHARD_INTERVAL);
            for (int i = 0; i < remaining; i++) {
                float angle = Mth.TWO_PI * i / FracturedMoonEntity.SHARDS + since * 0.03f;
                float spread = 3 + since * 0.15f;
                stack.pushPose();
                stack.translate(Mth.cos(angle) * spread, Mth.sin(angle * 2), Mth.sin(angle) * spread);
                body(stack, consumer, 2.2f, 0.7f, 0x8E7AA8, age + i * 20, false);
                stack.popPose();
            }
        }
    }

    public static class Dome extends Base<PrisonDomeEntity> {
        public Dome(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        protected void draw(PrisonDomeEntity entity, float age, float partialTick, PoseStack stack, VertexConsumer consumer) {
            boolean awakened = entity.getVariant() == PrisonDomeEntity.AWAKENED;
            float radius = PrisonDomeEntity.radiusOf(entity.getVariant()) * Math.min(1.0f, age / 6);
            CelestialMesh.sphere(consumer, stack, radius, 0, awakened ? 0x050008 : PURPLE, awakened ? 225 : 55, true);
            CelestialMesh.edges(consumer, stack, radius * 1.005f, awakened ? 0.25f : 0.1f, MAGENTA, awakened ? 3 : 1, true);
        }
    }

    private GravityRenderers() {}
}
