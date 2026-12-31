package com.github.toukencraft.toukencraft.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

public final class ToukenCraftTags {
    public static final TagKey<Item> TOUKEN_ITEMS = item("touken");
    public static final TagKey<Item> UCHIKO_ITEMS = item("uchiko");
    public static final TagKey<Item> TOUSOU_ITEMS = item("tousou");
    public static final TagKey<EntityType<?>> DANSHI_ENTITY_TYPES = TagKey.create(
            Registries.ENTITY_TYPE, ToukenCraft.id("danshi")
    );

    private ToukenCraftTags() {
    }

    private static TagKey<Item> item(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ToukenCraft.MOD_ID, path));
    }
}
