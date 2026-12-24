package com.gravity;

import com.gravity.entity.MeteorEntity;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.FoodComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.particle.DefaultParticleType;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Rarity;

import java.util.function.BooleanSupplier;

public final class ModContent {
    /** Client gán lại giá trị này; server không dùng. */
    public static BooleanSupplier CLIENT_HAS_POWER = () -> false;

    public static final Item FRUIT = new GravityFruitItem(new Item.Settings().maxCount(1).rarity(Rarity.EPIC)
            .food(new FoodComponent.Builder().hunger(0).saturationModifier(0f).alwaysEdible().build()));

    public static final DefaultParticleType ENERGY = particle("energy");
    public static final DefaultParticleType RING = particle("ring");
    public static final DefaultParticleType CORE = particle("core");
    public static final DefaultParticleType ORB = particle("orb");
    public static final DefaultParticleType WAVE = particle("wave");
    public static final DefaultParticleType SHOCKWAVE = particle("shockwave");
    public static final DefaultParticleType TRAIL = particle("trail");
    public static final DefaultParticleType BLAST = particle("blast");
    public static final DefaultParticleType ROCK = particle("rock");
    public static final DefaultParticleType DISTORT = particle("distort");

    public static final SoundEvent S_EAT = sound("eat");
    public static final SoundEvent S_CRUSH = sound("crush");
    public static final SoundEvent S_PUSH = sound("push");
    public static final SoundEvent S_HOLE = sound("blackhole");
    public static final SoundEvent S_METEOR = sound("meteor");
    public static final SoundEvent S_IMPACT = sound("impact");
    public static final SoundEvent S_DASH = sound("dash");
    public static final SoundEvent S_HIT = sound("hit");

    public static final EntityType<MeteorEntity> METEOR = FabricEntityTypeBuilder
            .<MeteorEntity>create(SpawnGroup.MISC, MeteorEntity::new)
            .dimensions(EntityDimensions.fixed(2.5f, 2.5f))
            .trackRangeBlocks(128).trackedUpdateRate(1).build();

    private static DefaultParticleType particle(String name) {
        return Registry.register(Registries.PARTICLE_TYPE, GravityMod.id(name), FabricParticleTypes.simple());
    }

    private static SoundEvent sound(String name) {
        return Registry.register(Registries.SOUND_EVENT, GravityMod.id(name), SoundEvent.of(GravityMod.id(name)));
    }

    public static void register() {
        Registry.register(Registries.ITEM, GravityMod.id("gravity_fruit"), FRUIT);
        Registry.register(Registries.ENTITY_TYPE, GravityMod.id("meteor"), METEOR);
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.FOOD_AND_DRINK).register(e -> e.add(FRUIT));
    }
}
