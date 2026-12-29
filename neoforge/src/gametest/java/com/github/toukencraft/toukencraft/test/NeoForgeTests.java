package com.github.toukencraft.toukencraft.test;

import com.github.toukencraft.toukencraft.ToukenCraft;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

@EventBusSubscriber(modid = ToukenCraft.MOD_ID)
public final class NeoForgeTests {
    @SubscribeEvent
    public static void register(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("migration"), () -> MigrationTest::run);
    }
}
