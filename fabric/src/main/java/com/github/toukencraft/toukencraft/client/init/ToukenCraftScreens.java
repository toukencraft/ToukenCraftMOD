package com.github.toukencraft.toukencraft.client.init;

import com.github.toukencraft.toukencraft.client.gui.ToukenGuiScreen;
import com.github.toukencraft.toukencraft.init.ToukenCraftMenus;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.core.Registry;


public class ToukenCraftScreens {
    public static void load() {
        MenuScreens.ScreenConstructor<ToukenGuiMenu, ToukenGuiScreen> screen = ToukenGuiScreen::new;
        Registry.register(BuiltInClientRegistries.MENU_SCREEN, ToukenCraftMenus.INVENTORY_KEY.identifier(), screen);
    }
}
