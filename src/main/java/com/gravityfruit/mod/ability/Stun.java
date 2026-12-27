package com.gravityfruit.mod.ability;

import com.gravityfruit.mod.GravityFruitMod;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Short stun: cannot walk, attack or cast. Kept in memory only, so nothing stays on a saved mob. */
@Mod.EventBusSubscriber(modid = GravityFruitMod.MODID)
public final class Stun {
    private static final Map<UUID, Long> UNTIL = new HashMap<>();

    public static void apply(LivingEntity target, int ticks) {
        UNTIL.merge(target.getUUID(), target.level().getGameTime() + ticks, Math::max);
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 6, false, false));
    }

    public static boolean isStunned(Entity entity) {
        if (entity.level().isClientSide) return false;
        Long until = UNTIL.get(entity.getUUID());
        if (until == null) return false;
        if (entity.level().getGameTime() < until) return true;
        UNTIL.remove(entity.getUUID());
        return false;
    }

    @SubscribeEvent
    public static void tick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (!isStunned(entity)) return;
        if (entity instanceof Mob mob) mob.getNavigation().stop();
        Vec3 motion = entity.getDeltaMovement();
        entity.setDeltaMovement(motion.x * 0.3, Math.min(motion.y, 0), motion.z * 0.3);
    }

    @SubscribeEvent
    public static void attack(LivingAttackEvent event) {
        Entity attacker = event.getSource().getEntity();
        if (attacker != null && isStunned(attacker)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void stopped(ServerStoppedEvent event) {
        UNTIL.clear();
    }

    private Stun() {}
}
