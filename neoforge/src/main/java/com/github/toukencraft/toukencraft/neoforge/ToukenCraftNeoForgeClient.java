package com.github.toukencraft.toukencraft.neoforge;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.client.gui.ToukenGuiScreen;
import com.github.toukencraft.toukencraft.client.renderer.ToukenEntityRenderer;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftEntities;
import com.github.toukencraft.toukencraft.init.ToukenCraftMenus;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD, modid = ToukenCraft.MOD_ID)
public final class ToukenCraftNeoForgeClient {
    private ToukenCraftNeoForgeClient() {
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ToukenCraftMenus.TOUKEN_INVENTORY.get(), ToukenGuiScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        for (var touken : ToukenEnum.values()) {
            event.registerEntityRenderer(
                    ToukenCraftEntities.TOUKEN_DANSHI.get(touken).get(),
                    context -> new ToukenEntityRenderer(context, touken.property.textureLocation(), touken.property.height())
            );
        }
    }
}
