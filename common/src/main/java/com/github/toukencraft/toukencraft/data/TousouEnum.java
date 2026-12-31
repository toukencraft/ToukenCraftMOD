package com.github.toukencraft.toukencraft.data;


public enum TousouEnum {
    BRONZE("tousou_bronze", 30, 10, 0, 8),
    SILVER("tousou_silver", 48, 15, 1, 9),
    GOLD("tousou_gold", 66, 20, 2, 10);

    public final String identifier;
    public final int durability, defense, toughness, enchantability;

    TousouEnum(String id, int multiplier, int defense, int toughness, int enchantability) {
        this.identifier = id;
        this.durability = 16 * multiplier;
        this.defense = defense;
        this.toughness = toughness;
        this.enchantability = enchantability;
    }
}
