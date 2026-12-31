package com.github.toukencraft.toukencraft.neoforge;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftCreativeModeTabs;
import com.github.toukencraft.toukencraft.menu.ToukenGuiData;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import com.github.toukencraft.toukencraft.platform.RegistryHandle;
import com.github.toukencraft.toukencraft.platform.ToukenCraftPlatform;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuProviderExtension;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

public final class NeoForgePlatform implements ToukenCraftPlatform {
    private final IEventBus eventBus;
    private final Map<Registry<?>, DeferredRegister<?>> registers = new IdentityHashMap<>();
    private final List<AttributeRegistration> attributes = new ArrayList<>();

    public NeoForgePlatform(IEventBus eventBus) {
        this.eventBus = eventBus;
    }

    @SuppressWarnings("unchecked")
    private <T> DeferredRegister<T> registerFor(Registry<T> registry) {
        return (DeferredRegister<T>) registers.computeIfAbsent(registry, ignored -> {
            DeferredRegister<T> created = DeferredRegister.create(registry.key(), ToukenCraft.MOD_ID);
            created.register(eventBus);
            return created;
        });
    }

    @Override
    public <B, T extends B> RegistryHandle<T> register(Registry<B> registry, ResourceKey<B> key, Supplier<T> factory) {
        var holder = registerFor(registry).register(key.identifier().getPath(), factory);
        return holder::get;
    }

    @Override
    public void registerEntityAttributes(ToukenEnum touken, RegistryHandle<EntityType<ToukenEntity>> entityType) {
        attributes.add(new AttributeRegistration(touken, entityType));
    }

    public void createEntityAttributes(EntityAttributeCreationEvent event) {
        for (var registration : attributes) {
            event.put(registration.entityType.get(), registration.touken.property.toAttribute().build());
        }
    }

    @Override
    public RegistryHandle<MenuType<ToukenGuiMenu>> registerMenu(ResourceKey<MenuType<?>> key) {
        return register(BuiltInRegistries.MENU, key,
                () -> IMenuTypeExtension.create((containerId, inventory, buffer) ->
                        new ToukenGuiMenu(containerId, inventory, ToukenGuiData.CODEC.decode(buffer))));
    }

    @Override
    public RegistryHandle<CreativeModeTab> registerCreativeTab(ResourceKey<CreativeModeTab> key) {
        return register(BuiltInRegistries.CREATIVE_MODE_TAB, key,
                () -> ToukenCraftCreativeModeTabs.configure(CreativeModeTab.builder())
                        .displayItems((parameters, output) -> ToukenCraftCreativeModeTabs.display(output::accept))
                        .build());
    }

    @Override
    public void openMenu(ServerPlayer player, ToukenEntity entity, ToukenGuiData data) {
        class Provider implements MenuProvider, IMenuProviderExtension {
            @Override
            public @NotNull Component getDisplayName() {
                return entity.getDisplayName();
            }

            @Override
            public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player menuPlayer) {
                return new ToukenGuiMenu(containerId, inventory, entity);
            }

            @Override
            public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buffer) {
                ToukenGuiData.CODEC.encode(buffer, data);
            }
        }
        player.openMenu(new Provider());
    }

    private record AttributeRegistration(
            ToukenEnum touken,
            RegistryHandle<EntityType<ToukenEntity>> entityType
    ) {
    }
}
