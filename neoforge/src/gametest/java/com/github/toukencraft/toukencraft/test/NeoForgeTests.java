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
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("reconnect"), () -> ReconnectTest::run);
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("recipes"), () -> GameplayTests::recipes);
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("anvil"), () -> GameplayTests::anvil);
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("armor"), () -> GameplayTests::armor);
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("follow"), () -> GameplayTests::follow);
        event.register(Registries.TEST_FUNCTION, ToukenCraft.id("targets"), () -> GameplayTests::targets);
    }
}
