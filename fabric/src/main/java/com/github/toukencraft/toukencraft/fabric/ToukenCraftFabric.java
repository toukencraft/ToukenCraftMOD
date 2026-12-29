package com.github.toukencraft.toukencraft.fabric;

import com.github.toukencraft.toukencraft.ToukenCraft;
import net.fabricmc.api.ModInitializer;

public final class ToukenCraftFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        ToukenCraft.initialize(new FabricPlatform());
    }
}
