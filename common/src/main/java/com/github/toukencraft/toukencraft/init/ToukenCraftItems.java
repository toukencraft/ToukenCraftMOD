package com.github.toukencraft.toukencraft.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.data.TousouEnum;
import com.github.toukencraft.toukencraft.item.ToukenItem;
import com.github.toukencraft.toukencraft.item.UchikoItem;
import com.github.toukencraft.toukencraft.item.equipment.TousouItem;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ToukenCraftItems {
    public static RegistryHandle<Item> UCHIKO;
    public static final Map<TousouEnum, RegistryHandle<TousouItem>> TOUSOU = new LinkedHashMap<>();
    public static final Map<ToukenEnum, RegistryHandle<ToukenItem>> TOUKEN = new LinkedHashMap<>();

    private ToukenCraftItems() {
    }

    public static void load() {
        var uchikoKey = ResourceKey.create(Registries.ITEM, ToukenCraft.id("uchiko"));
        UCHIKO = ToukenCraft.platform().register(BuiltInRegistries.ITEM, uchikoKey,
                () -> new UchikoItem(new Item.Properties().durability(100).setId(uchikoKey)));

        for (var touken : ToukenEnum.values()) {
            var key = ResourceKey.create(Registries.ITEM, ToukenCraft.id(touken.property.itemIdentifier()));
            var handle = ToukenCraft.platform().register(BuiltInRegistries.ITEM, key, () -> {
                var properties = new Item.Properties()
                        .sword(touken.property.toToolMaterial(), 3, -2.4f)
                        .setId(key);
                return new ToukenItem(properties, ToukenCraftEntities.TOUKEN_DANSHI.get(touken));
            });
            TOUKEN.put(touken, handle);
        }

        for (var tousou : TousouEnum.values()) {
            var key = ResourceKey.create(Registries.ITEM, ToukenCraft.id(tousou.identifier));
            var handle = ToukenCraft.platform().register(BuiltInRegistries.ITEM, key,
                    () -> new TousouItem(TousouItem.properties(tousou.material).setId(key)));
            TOUSOU.put(tousou, handle);
        }
    }
}
