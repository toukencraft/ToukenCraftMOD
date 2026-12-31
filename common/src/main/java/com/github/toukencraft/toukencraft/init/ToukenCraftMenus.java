package com.github.toukencraft.toukencraft.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;

public final class ToukenCraftMenus {
    public static final ResourceKey<MenuType<?>> INVENTORY_KEY = ResourceKey.create(Registries.MENU, ToukenCraft.id("touken_inventory_menu"));
    public static RegistryHandle<MenuType<ToukenGuiMenu>> TOUKEN_INVENTORY;

    private ToukenCraftMenus() {
    }

    public static void load() {
        TOUKEN_INVENTORY = ToukenCraft.platform().registerMenu(INVENTORY_KEY);
    }
}
