package com.github.toukencraft.toukencraft.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ToukenCraftEntities {
    public static final Map<ToukenEnum, RegistryHandle<EntityType<ToukenEntity>>> TOUKEN_DANSHI = new LinkedHashMap<>();

    private ToukenCraftEntities() {
    }

    public static void load() {
        for (var touken : ToukenEnum.values()) {
            var property = touken.property;
            ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, ToukenCraft.id(property.entityIdentifier()));
            RegistryHandle<EntityType<ToukenEntity>> handle = ToukenCraft.platform().register(
                    BuiltInRegistries.ENTITY_TYPE,
                    key,
                    () -> EntityType.Builder.of(ToukenEntity::new, MobCategory.CREATURE)
                            .sized(property.entityWidth(), property.height())
                            .eyeHeight(property.eyeHeight())
                            .attach(EntityAttachment.VEHICLE, 0, property.vehicleAttachmentY(), 0)
                            .build(key.location().toString())
            );
            TOUKEN_DANSHI.put(touken, handle);
            ToukenCraft.platform().registerEntityAttributes(touken, handle);
        }
    }
}
