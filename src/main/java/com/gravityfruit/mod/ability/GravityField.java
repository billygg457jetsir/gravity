package com.gravityfruit.mod.ability;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Velocity-based attraction with swirl and lift. Never teleports. */
public record GravityField(Vec3 center, double radius, double pull, double swirl, double lift) {
    private static final double MAX_SPEED = 0.9;

    /** intensity runs from 0 to 1 over the life of the field. */
    public void apply(Entity entity, double intensity) {
        Vec3 offset = center.subtract(entity.getBoundingBox().getCenter());
        double distance = offset.length();
        if (distance > radius || distance < 1.0E-3 || intensity <= 0) return;
        Vec3 toward = offset.scale(1.0 / distance);
        // Stronger the closer the entity gets, fading out right at the core so it cannot oscillate wildly.
        double closeness = 1.0 - distance / radius;
        double force = pull * (0.3 + 0.7 * closeness) * Math.min(1.0, distance / 1.5) * intensity;
        Vec3 tangent = new Vec3(-toward.z, 0, toward.x).scale(swirl * intensity);
        Vec3 motion = entity.getDeltaMovement().scale(0.6).add(toward.scale(force)).add(tangent)
                .add(0, lift * intensity, 0);
        if (motion.length() > MAX_SPEED) motion = motion.normalize().scale(MAX_SPEED);
        Combat.setMotion(entity, motion);
        entity.fallDistance = 0;
    }
}
