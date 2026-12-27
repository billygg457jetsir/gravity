package com.gravityfruit.mod.ability;

import com.gravityfruit.mod.entity.M1Entity;
import com.gravityfruit.mod.entity.MeteorEntity;
import com.gravityfruit.mod.registry.ModRegistry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;


/** What each move does once it has been validated. */
public final class Abilities {
    /** Aim high, far or full charge: meteors. Held: the line beam. Tap: the star slam. */
    public static void m1(ServerPlayer player, int stage, long held) {
        LivingEntity aimed = Combat.lookEntity(player, 40);
        BlockHitResult block = Combat.lookBlock(player, 40);
        boolean far = aimed == null && block.getType() == HitResult.Type.BLOCK
                && player.getEyePosition().distanceTo(block.getLocation()) > 20;
        int variant = held >= 20 || player.getXRot() < -30 || far ? M1Entity.METEOR
                : held >= 8 ? M1Entity.LINE : M1Entity.SLAM;
        M1Entity.spawn(player, variant);
    }

    /** F: throws the meteor boulder along the aim vector. */
    public static void launchBoulder(ServerPlayer player, boolean fromFlight) {
        Vec3 start = player.getEyePosition().add(player.getLookAngle().scale(2));
        MeteorEntity.spawn(player, MeteorEntity.LAUNCH, start, Combat.aimPoint(player, 48),
                fromFlight ? Balance.F_FLIGHT_LAUNCH_DAMAGE : Balance.F_TAP_LAUNCH_DAMAGE, fromFlight ? 5.0f : 4.0f, null);
        Combat.sound(player.serverLevel(), start, ModRegistry.LAUNCH.get(), 1.0f, 0.6f);
    }


    private Abilities() {}
}
