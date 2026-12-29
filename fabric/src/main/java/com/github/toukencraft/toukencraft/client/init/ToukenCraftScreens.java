package com.github.toukencraft.toukencraft.client.init;

import com.github.toukencraft.toukencraft.client.gui.ToukenGuiScreen;
import com.github.toukencraft.toukencraft.init.ToukenCraftMenus;
import net.minecraft.client.gui.screens.MenuScreens;


public class ToukenCraftScreens {
    public static void load() {
        MenuScreens.register(ToukenCraftMenus.TOUKEN_INVENTORY.get(), ToukenGuiScreen::new);
    }
}
