package com.github.toukencraft.toukencraft.neoforge;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.client.gui.ToukenGuiScreen;
import com.github.toukencraft.toukencraft.client.renderer.ToukenEntityRenderer;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftMenus;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(value = Dist.CLIENT, modid = ToukenCraft.MOD_ID)
public final class ToukenCraftNeoForgeClient {
    private ToukenCraftNeoForgeClient() {
    }

    @SubscribeEvent
    public static void registerClientTypes(RegisterEvent event) {
        event.register(ClientRegistries.MENU_SCREEN, ToukenCraftMenus.INVENTORY_KEY.identifier(),
                () -> (MenuScreens.ScreenConstructor<ToukenGuiMenu, ToukenGuiScreen>) ToukenGuiScreen::new);
        event.register(ClientRegistries.ENTITY_RENDERER, registry -> {
            for (var touken : ToukenEnum.values()) {
                registry.register(ToukenCraft.id(touken.property.entityIdentifier()),
                        ToukenEntityRenderer.provider(touken));
            }
        });
    }
}
