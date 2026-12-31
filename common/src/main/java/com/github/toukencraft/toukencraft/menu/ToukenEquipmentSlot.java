package com.github.toukencraft.toukencraft.menu;

import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

public class ToukenEquipmentSlot extends Slot {
    private final LivingEntity owner;
    private final EquipmentSlot equipmentSlot;
    private final Identifier emptyIcon;

    public ToukenEquipmentSlot(Container container, LivingEntity owner, EquipmentSlot equipmentSlot,
                               int slot, int x, int y, Identifier emptyIcon) {
        super(container, slot, x, y, Slot.Section.EQUIPMENT);
        this.owner = owner;
        this.equipmentSlot = equipmentSlot;
        this.emptyIcon = emptyIcon;
    }

    @Override
    public void setByPlayer(ItemStack newStack, ItemStack oldStack) {
        owner.onEquipItem(equipmentSlot, oldStack, newStack);
        super.setByPlayer(newStack, oldStack);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return owner.isEquippableInSlot(stack, equipmentSlot);
    }

    @Override
    public boolean isActive() {
        return owner.canUseSlot(equipmentSlot);
    }

    @Override
    public boolean mayPickup(Player player) {
        ItemStack stack = getItem();
        return (stack.isEmpty() || player.isCreative()
                || !EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE))
                && super.mayPickup(player);
    }

    @Override
    public Identifier getNoItemIcon() {
        return emptyIcon;
    }
}
