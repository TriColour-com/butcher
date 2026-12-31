package com.example.butchermod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.EntityTeleportEvent;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(ButcherMod.MODID)
public class ButcherMod {
    public static final String MODID = "butchermod";

    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MODID);

    public static final RegistryObject<EntityType<ButcherEntity>> BUTCHER = ENTITIES.register("butcher",
            () -> EntityType.Builder.of(ButcherEntity::new, MobCategory.MONSTER)
                    .sized(1.0F, 2.85F).clientTrackingRange(10).build(MODID + ":butcher"));

    public static final RegistryObject<EntityType<HarpoonEntity>> HARPOON = ENTITIES.register("harpoon",
            () -> EntityType.Builder.<HarpoonEntity>of(HarpoonEntity::new, MobCategory.MISC)
                    .sized(0.4F, 0.4F).clientTrackingRange(8).updateInterval(1).noSave()
                    .build(MODID + ":harpoon"));

    public static final RegistryObject<EntityType<PenangEntity>> PENANG = ENTITIES.register("penang",
            () -> EntityType.Builder.<PenangEntity>of(PenangEntity::new, MobCategory.MONSTER)
                    .sized(1.25F, 2.8F).clientTrackingRange(10).build(MODID + ":penang"));

    public static final RegistryObject<EntityType<SmallPenangEntity>> SMALL_PENANG =
            ENTITIES.register("small_penang",
                    () -> EntityType.Builder.<SmallPenangEntity>of(SmallPenangEntity::new, MobCategory.MISC)
                            .sized(0.38F, 0.65F).clientTrackingRange(10).updateInterval(1)
                            .build(MODID + ":small_penang"));

    public static final RegistryObject<EntityType<ChalkProjectile>> CHALK_PROJECTILE =
            ENTITIES.register("chalk_projectile",
                    () -> EntityType.Builder.<ChalkProjectile>of(ChalkProjectile::new, MobCategory.MISC)
                            .sized(0.20F, 0.20F).clientTrackingRange(8).updateInterval(1).noSave()
                            .build(MODID + ":chalk_projectile"));

    public static final RegistryObject<Item> PENANG_EGG = ITEMS.register("penang_spawn_egg",
            () -> new ForgeSpawnEggItem(PENANG, 0xF5B423, 0xEA848C, new Item.Properties()));

    public static final RegistryObject<Item> SMALL_PENANG_ITEM = ITEMS.register("small_penang",
            () -> new SmallPenangItem(new Item.Properties().durability(3)));

    public static final RegistryObject<Item> SPAWN_EGG = ITEMS.register("butcher_spawn_egg",
            () -> new ForgeSpawnEggItem(BUTCHER, 0xC7C8A2, 0x92664A, new Item.Properties()));

    public static final RegistryObject<MobEffect> PINNED = EFFECTS.register("pinned", PinnedEffect::new);

    public static final ResourceKey<DamageType> SLASH_DAMAGE =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(MODID, "butcher_slash"));

    private static class PinnedEffect extends MobEffect {
        PinnedEffect() {
            super(MobEffectCategory.HARMFUL, 0x5C1A14);
        }
    }

    public ButcherMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        bus.addListener(this::attributes);
        bus.addListener(this::creativeTab);
        MinecraftForge.EVENT_BUS.addListener(this::noPearlEscape);
        MinecraftForge.EVENT_BUS.addListener(this::noKnockback);
        MinecraftForge.EVENT_BUS.addListener(this::noChorusEscape);
        MinecraftForge.EVENT_BUS.addListener(this::redirectDamageToPencilDefender);
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ButcherConfig.SPEC);
    }

    private void attributes(EntityAttributeCreationEvent event) {
        event.put(BUTCHER.get(), ButcherEntity.createAttributes().build());
        event.put(PENANG.get(), ButcherEntity.createAttributes().build());
        event.put(SMALL_PENANG.get(), SmallPenangEntity.createAttributes().build());
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            event.accept(SPAWN_EGG.get());
            event.accept(PENANG_EGG.get());
            event.accept(SMALL_PENANG_ITEM.get());
        }
    }

    private void noKnockback(LivingKnockBackEvent event) {
        if (event.getEntity().hasEffect(PINNED.get())) {
            event.setCanceled(true);
        }
    }

    private void noPearlEscape(EntityTeleportEvent.EnderPearl event) {
        if (event.getEntity() instanceof LivingEntity living && living.hasEffect(PINNED.get())) {
            event.setCanceled(true);
        }
    }

    private void noChorusEscape(EntityTeleportEvent.ChorusFruit event) {
        if (event.getEntityLiving().hasEffect(PINNED.get())) {
            event.setCanceled(true);
        }
    }

    /** A living orbiting pencil intercepts hits for its owner and takes the damage instead. */
    private void redirectDamageToPencilDefender(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof net.minecraft.world.entity.player.Player player)
                || player.level().isClientSide || player.isCreative() || player.isSpectator()) return;

        SmallPenangEntity defender = player.level().getEntitiesOfClass(SmallPenangEntity.class,
                        player.getBoundingBox().inflate(64.0), small -> small.isAlive() && small.isOwnedBy(player))
                .stream()
                .min(java.util.Comparator.comparingDouble(SmallPenangEntity::getHealth))
                .orElse(null);
        if (defender == null) return;

        event.setCanceled(true);
        defender.invulnerableTime = 0;
        defender.hurt(event.getSource(), event.getAmount());
    }
}
