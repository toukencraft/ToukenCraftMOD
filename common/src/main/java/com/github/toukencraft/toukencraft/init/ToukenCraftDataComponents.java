package com.github.toukencraft.toukencraft.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import com.mojang.serialization.Codec;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;

import java.util.List;

public final class ToukenCraftDataComponents {
    public static RegistryHandle<DataComponentType<List<String>>> TOUKEN_TAG;

    private ToukenCraftDataComponents() {
    }

    public static void load() {
        ResourceKey<DataComponentType<?>> key = ResourceKey.create(Registries.DATA_COMPONENT_TYPE, ToukenCraft.id("touken_tag"));
        TOUKEN_TAG = ToukenCraft.platform().register(
                BuiltInRegistries.DATA_COMPONENT_TYPE,
                key,
                () -> DataComponentType.<List<String>>builder().persistent(Codec.STRING.listOf()).build()
        );
    }
}
