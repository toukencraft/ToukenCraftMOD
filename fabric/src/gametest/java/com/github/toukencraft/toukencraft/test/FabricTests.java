package com.github.toukencraft.toukencraft.test;

import com.github.toukencraft.toukencraft.ToukenCraft;
import net.fabricmc.api.ModInitializer;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;

public final class FabricTests implements ModInitializer {
    @Override
    public void onInitialize() {
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("migration"), MigrationTest::run);
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("reconnect"), ReconnectTest::run);
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("recipes"), GameplayTests::recipes);
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("anvil"), GameplayTests::anvil);
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("armor"), GameplayTests::armor);
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("follow"), GameplayTests::follow);
        Registry.register(BuiltInRegistries.TEST_FUNCTION, ToukenCraft.id("targets"), GameplayTests::targets);
    }
}
