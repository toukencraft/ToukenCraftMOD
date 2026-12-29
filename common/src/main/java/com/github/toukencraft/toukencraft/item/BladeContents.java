package com.github.toukencraft.toukencraft.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

import java.util.ArrayList;
import java.util.List;

/** The first 15 positions are cargo. Only the item form stores armor in slot 15. */
public final class BladeContents {
    public static final int SIZE = 15;

    private BladeContents() {}

    public static ItemContainerContents snapshot(SimpleContainer cargo, ItemStack armor) {
        List<ItemStack> items = new ArrayList<>(SIZE + 1);
        for (int i = 0; i < SIZE; i++) items.add(cargo.getItem(i));
        if (!armor.isEmpty()) items.add(armor);
        return ItemContainerContents.fromItems(items);
    }

    public static ItemStack restore(ItemContainerContents contents, SimpleContainer cargo) {
        var items = contents.allItemsCopyStream().toList();
        cargo.clearContent();
        for (int i = 0; i < Math.min(SIZE, items.size()); i++) cargo.setItem(i, items.get(i));
        return items.size() > SIZE ? items.get(SIZE) : ItemStack.EMPTY;
    }

    public static void store(ItemStack blade, SimpleContainer cargo, ItemStack armor) {
        if (cargo.isEmpty() && armor.isEmpty()) blade.remove(DataComponents.CONTAINER);
        else blade.set(DataComponents.CONTAINER, snapshot(cargo, armor));
    }

    public static void onBreak(ItemStack blade, Entity user) {
        if (!(blade.getItem() instanceof ToukenItem) || user == null || !(user.level() instanceof ServerLevel level)) return;
        var contents = blade.remove(DataComponents.CONTAINER);
        if (contents != null) contents.nonEmptyItemCopyStream().forEach(stack -> drop(level, user, stack));
    }

    public static void drop(ServerLevel level, Entity carrier, ItemStack stack) {
        if (!stack.isEmpty() && !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) {
            carrier.spawnAtLocation(level, stack);
        }
    }
}
