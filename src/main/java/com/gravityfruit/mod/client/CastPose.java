package com.gravityfruit.mod.client;

import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.ability.CTimeline;
import com.gravityfruit.mod.ability.VTimeline;
import com.gravityfruit.mod.entity.CataclysmEntity;
import com.gravityfruit.mod.entity.SkillEntity;
import com.gravityfruit.mod.entity.VortexEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Body and arm poses of the moves, built from vanilla model poses (no animation library). */
@Mod.EventBusSubscriber(modid = GravityFruitMod.MODID, value = Dist.CLIENT)
public final class CastPose {
    @SubscribeEvent
    public static void pose(RenderPlayerEvent.Pre event) {
        if (!(event.getEntity() instanceof AbstractClientPlayer player)) return;
        for (Entity entity : player.clientLevel.entitiesForRendering()) {
            if (entity instanceof CataclysmEntity attack && attack.clientOwner() == player) raise(event, player, attack);
            if (entity instanceof VortexEntity) vortexPose(event, player, entity);
            if (!(entity instanceof SkillEntity skill) || skill.clientOwner() != player) continue;
            boolean charging = skill.charging();
            // X ends the pose at once on release: no end lag.
            if (!charging && (skill.getVariant() == SkillEntity.X || skill.tickCount - skill.released() > 24)) continue;
            PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
            HumanoidModel.ArmPose main = null;
            switch (skill.getVariant()) {
                case SkillEntity.Z -> {
                    model.crouching = charging;
                    main = charging ? HumanoidModel.ArmPose.CROSSBOW_HOLD : HumanoidModel.ArmPose.BOW_AND_ARROW;
                }
                default -> main = HumanoidModel.ArmPose.BOW_AND_ARROW;
            }
            boolean right = player.getMainArm() == HumanoidArm.RIGHT;
            if (main != null) {
                if (right) model.rightArmPose = main;
                else model.leftArmPose = main;
            }
        }
    }

    private static void vortexPose(RenderPlayerEvent.Pre event, AbstractClientPlayer player, Entity entity) {
        {
            if (!(entity instanceof VortexEntity vortex) || vortex.clientOwner() != player) return;
            PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
            int age = vortex.tickCount;
            boolean tap = vortex.getVariant() == VortexEntity.TAP;
            if (age >= (tap ? CTimeline.TAP_FLY + 8 : CTimeline.IGNITE)) return;
            model.crouching = tap ? age < CTimeline.TAP_FLY : age < CTimeline.BURST;
            HumanoidModel.ArmPose arm = tap ? HumanoidModel.ArmPose.BOW_AND_ARROW
                    : age < CTimeline.BURST ? HumanoidModel.ArmPose.CROSSBOW_HOLD : HumanoidModel.ArmPose.THROW_SPEAR;
            if (player.getMainArm() == HumanoidArm.RIGHT) model.rightArmPose = arm;
            else model.leftArmPose = arm;
        }
    }

    private static void raise(RenderPlayerEvent.Pre event, AbstractClientPlayer player, CataclysmEntity attack) {
        PlayerModel<AbstractClientPlayer> model = event.getRenderer().getModel();
        if (attack.phase() == CataclysmEntity.EXPLODING) return;
        if (player.getMainArm() == HumanoidArm.RIGHT) model.rightArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
        else model.leftArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
        if (attack.cinematic()) {
            float t = attack.phaseAge(0);
            // Hands cup the orb in front of the chest, later one arm is raised.
            if (t >= VTimeline.ORB && t < VTimeline.ARM) {
                model.rightArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
                model.leftArmPose = HumanoidModel.ArmPose.CROSSBOW_HOLD;
            }
            return;
        }
        if (attack.phase() == CataclysmEntity.CHARGING) {
            model.rightArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
            model.leftArmPose = HumanoidModel.ArmPose.THROW_SPEAR;
        }
    }

    private CastPose() {}
}
