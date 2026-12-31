package com.github.toukencraft.toukencraft.fabric;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftCreativeModeTabs;
import com.github.toukencraft.toukencraft.menu.ToukenGuiData;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import com.github.toukencraft.toukencraft.platform.ToukenCraftPlatform;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

public final class FabricPlatform implements ToukenCraftPlatform {
    @Override
    public <B, T extends B> RegistryHandle<T> register(Registry<B> registry, ResourceKey<B> key, Supplier<T> factory) {
        T value = factory.get();
        Registry.register(registry, key, value);
        return () -> value;
    }

    @Override
    public void registerEntityAttributes(ToukenEnum touken, RegistryHandle<EntityType<ToukenEntity>> entityType) {
        FabricDefaultAttributeRegistry.register(entityType.get(), touken.property.toAttribute().build());
    }

    @Override
    public RegistryHandle<MenuType<ToukenGuiMenu>> registerMenu(ResourceKey<MenuType<?>> key) {
        var type = new ExtendedScreenHandlerType<>(ToukenGuiMenu::new, ToukenGuiData.CODEC);
        MenuType<ToukenGuiMenu> registered = Registry.register(BuiltInRegistries.MENU, key.identifier(), type);
        return () -> registered;
    }

    @Override
    public RegistryHandle<CreativeModeTab> registerCreativeTab(ResourceKey<CreativeModeTab> key) {
        var tab = ToukenCraftCreativeModeTabs.configure(FabricItemGroup.builder())
                        .displayItems((parameters, output) -> ToukenCraftCreativeModeTabs.display(output::accept))
                        .build();
        CreativeModeTab registered = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, key, tab);
        return () -> registered;
    }

    @Override
    public void openMenu(ServerPlayer player, ToukenEntity entity, ToukenGuiData data) {
        player.openMenu(new ExtendedScreenHandlerFactory<ToukenGuiData>() {
            @Override
            public ToukenGuiData getScreenOpeningData(ServerPlayer serverPlayer) {
                return data;
            }

            @Override
            public @NotNull Component getDisplayName() {
                return entity.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
                return new ToukenGuiMenu(containerId, inventory, entity);
            }
        });
    }
}
