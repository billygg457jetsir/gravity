package com.gravity.mixin;

import com.gravity.client.ClientState;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BipedEntityModel.class)
public abstract class BipedModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart body;
    @Shadow @Final public ModelPart rightLeg;

    @Inject(method = "setAngles(Lnet/minecraft/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void gravity$pose(T entity, float a, float b, float c, float d, float e, CallbackInfo ci) {
        if (!(entity instanceof PlayerEntity)) return;
        ClientState.Anim anim = ClientState.anims.get(entity.getId());
        if (anim == null) return;
        float k = (float) Math.sin(Math.PI * anim.age / anim.length()); // 0 -> 1 -> 0
        switch (anim.id) {
            case 0 -> { rightArm.pitch = -3.0f * (1 - (float) anim.age / anim.length()); leftArm.pitch = rightArm.pitch; }
            case 1 -> { rightArm.roll = 1.6f * k; leftArm.roll = -1.6f * k; }
            case 2 -> { rightArm.pitch = -1.6f * k; rightArm.yaw = -0.3f; leftArm.pitch = -1.6f * k; leftArm.yaw = 0.3f; }
            case 3 -> { rightArm.pitch = -3.1f * k; }
            case 4 -> { rightArm.pitch = 0.9f * k; leftArm.pitch = 0.9f * k; }
            case 5 -> { rightArm.pitch = -1.7f * k; body.yaw = -0.4f * k; }
            case 6 -> { leftArm.pitch = -1.7f * k; body.yaw = 0.4f * k; }
            case 7 -> { rightArm.pitch = -1.5f * k; rightArm.yaw = -1.0f * k; body.yaw = -0.6f * k; }
            case 8 -> { rightLeg.pitch = -1.6f * k; }
            default -> { rightArm.pitch = -2.8f * k; leftArm.pitch = -2.8f * k; body.pitch = 0.2f * k; }
        }
    }
}
