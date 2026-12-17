package com.djelloul.aicompanion.registry;

import com.djelloul.aicompanion.AICompanionMod;
import com.djelloul.aicompanion.entity.AICompanionEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, AICompanionMod.MOD_ID);

    public static final RegistryObject<EntityType<AICompanionEntity>> AI_COMPANION =
            ENTITIES.register("ai_companion", () ->
                    EntityType.Builder.<AICompanionEntity>of(AICompanionEntity::new, MobCategory.MISC)
                            .sized(0.6f, 1.8f)
                            .clientTrackingRange(10)
                            .updateInterval(3)
                            .build("ai_companion")
            );
}