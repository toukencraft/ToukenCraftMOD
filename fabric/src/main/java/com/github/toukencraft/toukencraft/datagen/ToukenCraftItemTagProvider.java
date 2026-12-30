package com.github.toukencraft.toukencraft.datagen;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftTags;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

import java.util.concurrent.CompletableFuture;


/** Itemにタグを追加するクラス */
public class ToukenCraftItemTagProvider extends FabricTagsProvider.ItemTagsProvider {
    /** 刀剣のタグ */
    public static final TagKey<Item> TOUKEN_ITEMS = ToukenCraftTags.TOUKEN_ITEMS;

    /** 打粉のタグ */
    public static final TagKey<Item> UCHIKO_ITEMS = ToukenCraftTags.UCHIKO_ITEMS;

    /** 刀装のタグ */
    public static final TagKey<Item> TOUSOU_ITEMS = ToukenCraftTags.TOUSOU_ITEMS;

    public ToukenCraftItemTagProvider(FabricPackOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    @Override
    protected void addTags(HolderLookup.Provider provider) {
        valueLookupBuilder(TOUKEN_ITEMS).add(ToukenCraftItems.TOUKEN.entrySet().stream()
                .filter(entry -> entry.getKey() != ToukenEnum.TEST)
                .map(entry -> entry.getValue().get())
                .toArray(Item[]::new));
        valueLookupBuilder(UCHIKO_ITEMS).add(ToukenCraftItems.UCHIKO.get());
        valueLookupBuilder(TOUSOU_ITEMS).add(ToukenCraftItems.TOUSOU.values().stream().map(handle -> handle.get()).toArray(Item[]::new));
    }
}
