package com.github.toukencraft.toukencraft.datagen;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftTags;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricTagsProvider;
import net.minecraft.core.HolderLookup;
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
        var tag = builder(TOUKEN_ITEMS);
        ToukenCraftItems.TOUKEN.forEach((touken, handle) -> {
            if (touken != ToukenEnum.TEST) tag.add(handle.get().builtInRegistryHolder().key());
        });
        builder(UCHIKO_ITEMS).add(ToukenCraftItems.UCHIKO.get().builtInRegistryHolder().key());
        var armor = builder(TOUSOU_ITEMS);
        ToukenCraftItems.TOUSOU.values().forEach(handle -> armor.add(handle.get().builtInRegistryHolder().key()));
    }
}
