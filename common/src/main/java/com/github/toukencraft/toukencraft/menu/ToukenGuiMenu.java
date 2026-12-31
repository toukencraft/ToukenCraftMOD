package com.github.toukencraft.toukencraft.menu;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftMenus;
import com.github.toukencraft.toukencraft.init.ToukenCraftTags;
import com.github.toukencraft.toukencraft.item.BladeContents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public final class ToukenGuiMenu extends AbstractContainerMenu {
    private static final int PLAYER = BladeContents.SIZE;
    private static final int HOTBAR = PLAYER + 27;
    private static final int BLADE = HOTBAR + 9;
    private static final int ARMOR = BLADE + 1;

    public final @Nullable ToukenEntity toukenEntity;
    private final Container cargo;

    public ToukenGuiMenu(int id, Inventory inventory, ToukenGuiData data) {
        this(id, inventory, inventory.player.level().getEntity(data.entityId()) instanceof ToukenEntity entity
                && entity.getUUID().equals(data.uuid()) ? entity : null);
    }

    public ToukenGuiMenu(int id, Inventory inventory, @Nullable ToukenEntity entity) {
        super(ToukenCraftMenus.TOUKEN_INVENTORY.get(), id);
        toukenEntity = entity;
        // Keep slot numbering stable if the mob disappeared before the opening packet arrived.
        cargo = entity == null ? new SimpleContainer(BladeContents.SIZE) : entity.getInventory();
        cargo.startOpen(inventory.player);
        for (int i = 0; i < BladeContents.SIZE; i++) {
            addSlot(new Slot(cargo, i, 80 + i % 5 * 18, 18 + i / 5 * 18, Slot.Section.CONTAINER));
        }
        addStandardInventorySlots(inventory, 8, 84);
        var blade = entity == null ? new SimpleContainer(1) : entity.createEquipmentSlotContainer(EquipmentSlot.MAINHAND);
        addSlot(new Slot(blade, 0, 8, 18, Slot.Section.EQUIPMENT) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        if (entity == null) {
            addSlot(new Slot(new SimpleContainer(1), 0, 8, 36, Slot.Section.EQUIPMENT));
        } else {
            addSlot(new ToukenEquipmentSlot(entity.createEquipmentSlotContainer(EquipmentSlot.CHEST),
                    entity, EquipmentSlot.CHEST, 0, 8, 36, ToukenCraft.id("container/slot/tousou")) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return stack.is(ToukenCraftTags.TOUSOU_ITEMS);
                }
            });
        }
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        cargo.stopOpen(player);
    }

    @Override
    public boolean stillValid(Player player) {
        return toukenEntity != null && toukenEntity.mayOpen(player) && cargo.stillValid(player);
    }

    @Override
    public void clicked(int index, int button, ContainerInput input, Player player) {
        if (index != BLADE && stillValid(player)) super.clicked(index, button, input, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || index == BLADE || !stillValid(player)) return ItemStack.EMPTY;
        var slot = getSlot(index);
        if (!slot.hasItem() || !slot.mayPickup(player)) return ItemStack.EMPTY;
        var stack = slot.getItem();
        var original = stack.copy();
        boolean moved;
        if (index < PLAYER || index == ARMOR) {
            moved = moveItemStackTo(stack, PLAYER, BLADE, true);
        } else {
            moved = moveItemStackTo(stack, ARMOR, ARMOR + 1, false)
                    || moveItemStackTo(stack, 0, PLAYER, false)
                    || (index < HOTBAR ? moveItemStackTo(stack, HOTBAR, BLADE, false)
                                       : moveItemStackTo(stack, PLAYER, HOTBAR, false));
        }
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
