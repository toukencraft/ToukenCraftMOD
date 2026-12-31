package com.github.toukencraft.toukencraft.test.manual.environment;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.data.TousouEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftEntities;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import com.github.toukencraft.toukencraft.item.BladeContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TestEntities {
    public static ItemStack blade(ToukenEnum kind) {
        return new ItemStack(ToukenCraftItems.TOUKEN.get(kind).get());
    }

    public static ItemStack packed(int count, boolean armor) {
        var blade = blade(ToukenEnum.TEST);
        var bag = new SimpleContainer(15);
        for (int i = 0; i < count; i++) {
            bag.setItem(i, new ItemStack(i % 2 == 0 ? Items.EMERALD : Items.DIAMOND, i + 1));
        }
        var chest = armor ? new ItemStack(ToukenCraftItems.TOUSOU.get(TousouEnum.GOLD).get()) : ItemStack.EMPTY;
        if (armor) chest.setDamageValue(12);
        BladeContents.store(blade, bag, chest);
        return blade;
    }

    public static <T extends Entity> T spawn(ServerPlayer p, EntityType<T> type, double x, double z) {
        var entity = type.create(p.level(), EntitySpawnReason.COMMAND);
        if (entity == null) throw new IllegalStateException("Cannot create " + type);
        entity.snapTo(x + .5, TestWorld.feetY(p.level()), z + .5, 180, 0);
        if (!p.level().addFreshEntity(entity)) throw new IllegalStateException("Cannot add " + type);
        return entity;
    }

    public static ToukenEntity actor(ServerPlayer p, ToukenEnum kind, double x, double z, ItemStack blade) {
        var mob = spawn(p, ToukenCraftEntities.TOUKEN_DANSHI.get(kind).get(), x, z);
        mob.manifest(p, blade);
        mob.setNoAi(true);
        return mob;
    }

    public static ToukenEntity dummy(ServerPlayer p, double x, double z) {
        return actor(p, ToukenEnum.TEST, x, z, blade(ToukenEnum.TEST));
    }
}
