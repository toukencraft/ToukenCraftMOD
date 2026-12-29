package com.github.toukencraft.toukencraft.platform;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.menu.ToukenGuiData;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

import java.util.function.Supplier;

public interface ToukenCraftPlatform {
    <B, T extends B> RegistryHandle<T> register(Registry<B> registry, ResourceKey<B> key, Supplier<T> factory);

    void registerEntityAttributes(ToukenEnum touken, RegistryHandle<EntityType<ToukenEntity>> entityType);

    RegistryHandle<net.minecraft.world.inventory.MenuType<ToukenGuiMenu>> registerMenu(
            ResourceKey<net.minecraft.world.inventory.MenuType<?>> key
    );

    RegistryHandle<net.minecraft.world.item.CreativeModeTab> registerCreativeTab(
            ResourceKey<net.minecraft.world.item.CreativeModeTab> key
    );

    void openMenu(ServerPlayer player, ToukenEntity entity, ToukenGuiData data);
}
