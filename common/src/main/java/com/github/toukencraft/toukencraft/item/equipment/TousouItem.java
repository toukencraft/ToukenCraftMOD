package com.github.toukencraft.toukencraft.item.equipment;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.data.TousouEnum;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;

// No allowed-entities component in 1.21. Keep this out of vanilla player armor slots.
public final class TousouItem extends Item {
    public final TousouEnum type;

    public TousouItem(TousouEnum type) {
        super(new Properties().durability(type.durability).attributes(ItemAttributeModifiers.builder()
                .add(Attributes.ARMOR, modifier(type.defense), EquipmentSlotGroup.CHEST)
                .add(Attributes.ARMOR_TOUGHNESS, modifier(type.toughness), EquipmentSlotGroup.CHEST).build()));
        this.type = type;
    }

    private static AttributeModifier modifier(int amount) {
        return new AttributeModifier(ToukenCraft.id("armor.chestplate"), amount, AttributeModifier.Operation.ADD_VALUE);
    }

    @Override public int getEnchantmentValue() { return type.enchantability; }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return switch (type) {
            case BRONZE -> material.is(ItemTags.COPPER_ORES);
            case SILVER -> material.is(Items.IRON_INGOT);
            case GOLD -> material.is(Items.GOLD_INGOT);
        };
    }
}
