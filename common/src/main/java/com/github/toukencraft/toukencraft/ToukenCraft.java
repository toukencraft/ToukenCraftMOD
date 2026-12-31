package com.github.toukencraft.toukencraft;

import com.github.toukencraft.toukencraft.init.*;
import com.github.toukencraft.toukencraft.platform.ToukenCraftPlatform;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class ToukenCraft {
    public static final String MOD_ID = "toukencraft";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static ToukenCraftPlatform platform;

    private ToukenCraft() {
    }

    public static void initialize(ToukenCraftPlatform implementation) {
        if (platform != null) {
            throw new IllegalStateException("ToukenCraft is already initialized");
        }
        platform = implementation;
        LOGGER.info("Initializing ToukenCraft");
        ToukenCraftDataComponents.load();
        ToukenCraftEntities.load();
        ToukenCraftItems.load();
        ToukenCraftCreativeModeTabs.load();
        ToukenCraftMenus.load();
    }

    public static ToukenCraftPlatform platform() {
        if (platform == null) {
            throw new IllegalStateException("ToukenCraft platform is not initialized");
        }
        return platform;
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
