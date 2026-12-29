package com.github.toukencraft.toukencraft.neoforge;

import com.github.toukencraft.toukencraft.ToukenCraft;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(ToukenCraft.MOD_ID)
public final class ToukenCraftNeoForge {
    public ToukenCraftNeoForge(IEventBus eventBus) {
        var platform = new NeoForgePlatform(eventBus);
        ToukenCraft.initialize(platform);
        eventBus.addListener(platform::createEntityAttributes);
    }
}
