package com.github.toukencraft.toukencraft.init;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;

public final class ToukenCraftCreativeModeTabs {
    public static RegistryHandle<CreativeModeTab> TOUKENCRAFT;

    private ToukenCraftCreativeModeTabs() {
    }

    public static CreativeModeTab.Builder configure(CreativeModeTab.Builder builder) {
        return builder.title(Component.translatable("itemGroup.toukencraft.toukencraft"))
                .icon(() -> new ItemStack(ToukenCraftItems.TOUKEN.get(ToukenEnum.YAMANBAGIRI_KUNIHIRO).get()));
    }

    public static void display(java.util.function.Consumer<net.minecraft.world.item.Item> output) {
        ToukenCraftItems.TOUKEN.values().forEach(handle -> output.accept(handle.get()));
        ToukenCraftItems.TOUSOU.values().forEach(handle -> output.accept(handle.get()));
        output.accept(ToukenCraftItems.UCHIKO.get());
    }

    public static void load() {
        var key = ResourceKey.create(Registries.CREATIVE_MODE_TAB, ToukenCraft.id("toukencraft"));
        TOUKENCRAFT = ToukenCraft.platform().registerCreativeTab(key);
    }
}
