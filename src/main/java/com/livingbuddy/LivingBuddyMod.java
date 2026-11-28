package com.livingbuddy;

import com.livingbuddy.entity.LivingBuddyEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

public final class LivingBuddyMod implements ModInitializer {
    public static final String MOD_ID = "living_buddy_ai";
    public static final Identifier BUDDY_ID = Identifier.of(MOD_ID, "living_buddy");
    public static final RegistryKey<EntityType<?>> BUDDY_KEY =
            RegistryKey.of(RegistryKeys.ENTITY_TYPE, BUDDY_ID);

    public static final EntityType<LivingBuddyEntity> LIVING_BUDDY = Registry.register(
            Registries.ENTITY_TYPE,
            BUDDY_ID,
            EntityType.Builder.create(LivingBuddyEntity::new, SpawnGroup.CREATURE)
                    .dimensions(0.6F, 1.8F)
                    .maxTrackingRange(10)
                    .trackingTickInterval(2)
                    .build(BUDDY_KEY)
    );

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(LIVING_BUDDY, LivingBuddyEntity.createBuddyAttributes());
    }
}
