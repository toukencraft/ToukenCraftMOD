package com.github.toukencraft.toukencraft.datagen;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftTags;
import com.github.toukencraft.toukencraft.init.ToukenCraftEntities;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;

import java.util.concurrent.CompletableFuture;


/** EntityTypeにタグを追加するクラス */
public class ToukenCraftEntityTypeTagProvider extends FabricTagsProvider.EntityTypeTagsProvider {
    /** 刀剣男士のタグ */
    public static final TagKey<EntityType<?>> DANSHI_ENTITY_TYPES = ToukenCraftTags.DANSHI_ENTITY_TYPES;

    public ToukenCraftEntityTypeTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        var tag = builder(DANSHI_ENTITY_TYPES);
        ToukenCraftEntities.TOUKEN_DANSHI.forEach((touken, handle) -> {
            if (touken != ToukenEnum.TEST) tag.add(handle.get().builtInRegistryHolder().key());
        });
    }
}
