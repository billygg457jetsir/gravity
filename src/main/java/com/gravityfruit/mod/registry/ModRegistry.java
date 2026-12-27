package com.gravityfruit.mod.registry;

import com.gravityfruit.mod.entity.SkillEntity;
import com.gravityfruit.mod.entity.GravityShardEntity;
import com.gravityfruit.mod.entity.VortexEntity;
import com.gravityfruit.mod.entity.CataclysmEntity;
import com.gravityfruit.mod.entity.M1Entity;
import com.gravityfruit.mod.GravityFruitMod;
import com.gravityfruit.mod.entity.FracturedMoonEntity;
import com.gravityfruit.mod.entity.GravityAuraEntity;
import com.gravityfruit.mod.entity.MeteorEntity;
import com.gravityfruit.mod.entity.OrbitalBoulderEntity;
import com.gravityfruit.mod.entity.PrisonDomeEntity;
import com.gravityfruit.mod.entity.SingularityEntity;
import com.gravityfruit.mod.item.GravityFruitItem;
import com.gravityfruit.mod.item.GravityRemoverItem;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRegistry {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, GravityFruitMod.MODID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, GravityFruitMod.MODID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, GravityFruitMod.MODID);
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, GravityFruitMod.MODID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, GravityFruitMod.MODID);

    public static final RegistryObject<Item> GRAVITY_FRUIT = ITEMS.register("gravity_fruit", () -> new GravityFruitItem(
            new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)
                    .food(new FoodProperties.Builder().nutrition(2).saturationMod(0.3f).alwaysEat().build())));
    public static final RegistryObject<Item> GRAVITY_REMOVER = ITEMS.register("gravity_remover",
            () -> new GravityRemoverItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)));

    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.gravityfruit"))
            .icon(() -> new ItemStack(GRAVITY_FRUIT.get()))
            .displayItems((params, output) -> {
                output.accept(GRAVITY_FRUIT.get());
                output.accept(GRAVITY_REMOVER.get());
            }).build());

    public static final RegistryObject<EntityType<SingularityEntity>> SINGULARITY = entity("singularity", SingularityEntity::new, 1.0f, 3);
    public static final RegistryObject<EntityType<OrbitalBoulderEntity>> BOULDER = entity("orbital_boulder", OrbitalBoulderEntity::new, 0.6f, 1);
    public static final RegistryObject<EntityType<GravityAuraEntity>> AURA = entity("gravity_aura", GravityAuraEntity::new, 0.5f, 20);
    public static final RegistryObject<EntityType<MeteorEntity>> METEOR = entity("meteor", MeteorEntity::new, 1.0f, 2);
    public static final RegistryObject<EntityType<FracturedMoonEntity>> MOON = entity("fractured_moon", FracturedMoonEntity::new, 2.0f, 20);
    public static final RegistryObject<EntityType<PrisonDomeEntity>> DOME = entity("prison_dome", PrisonDomeEntity::new, 1.0f, 1);

    public static final RegistryObject<EntityType<SkillEntity>> SKILL = entity("skill", SkillEntity::new, 1.0f, 1);

    public static final RegistryObject<EntityType<GravityShardEntity>> SHARD = entity("shard", GravityShardEntity::new, 0.5f, 20);
    public static final RegistryObject<EntityType<VortexEntity>> VORTEX = entity("vortex", VortexEntity::new, 1.0f, 1);
    public static final RegistryObject<EntityType<M1Entity>> M1 = entity("m1", M1Entity::new, 1.0f, 10);
    public static final RegistryObject<EntityType<CataclysmEntity>> CATACLYSM = entity("cataclysm", CataclysmEntity::new, 1.0f, 1);

    public static final RegistryObject<SimpleParticleType> SINGULARITY_PARTICLE = PARTICLES.register("singularity", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> RING_PARTICLE = PARTICLES.register("gravity_ring", () -> new SimpleParticleType(true));
    public static final RegistryObject<SimpleParticleType> TRAIL_PARTICLE = PARTICLES.register("meteor_trail", () -> new SimpleParticleType(true));

    public static final RegistryObject<SoundEvent> BOOM = sound("boom");
    public static final RegistryObject<SoundEvent> HUM = sound("hum");
    public static final RegistryObject<SoundEvent> LAUNCH = sound("launch");
    public static final RegistryObject<SoundEvent> IMPACT = sound("impact");

    public static final ResourceKey<DamageType> GRAVITY_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, GravityFruitMod.id("gravity"));
    public static final ResourceKey<DamageType> DARK_MATTER_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, GravityFruitMod.id("dark_matter"));
    public static final TagKey<EntityType<?>> SEA_MONSTERS = TagKey.create(Registries.ENTITY_TYPE, GravityFruitMod.id("sea_monsters"));

    public static final GameRules.Key<GameRules.BooleanValue> GRIEFING =
            GameRules.register("gravityFruitGriefing", GameRules.Category.PLAYER, GameRules.BooleanValue.create(false));

    public static final GameRules.Key<GameRules.BooleanValue> SCREEN_SHAKE =
            GameRules.register("gravityFruitScreenShake", GameRules.Category.PLAYER, GameRules.BooleanValue.create(true));

    private static <T extends Entity> RegistryObject<EntityType<T>> entity(String name, EntityType.EntityFactory<T> factory,
                                                                          float size, int updateInterval) {
        return ENTITIES.register(name, () -> EntityType.Builder.of(factory, MobCategory.MISC)
                .sized(size, size).clientTrackingRange(12).updateInterval(updateInterval)
                .noSave().noSummon().fireImmune().build(name));
    }

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(GravityFruitMod.id(name)));
    }

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        SOUNDS.register(bus);
        TABS.register(bus);
    }

    private ModRegistry() {}
}
