package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class ModelScenario implements Scenario {
    @Override
    public void setup(ServerPlayer p) {
        var kinds = ToukenEnum.values();
        int slot = 0;
        for (var kind : kinds) {
            TestEntities.actor(p, kind, (slot - (kinds.length - 1) / 2.0) * 1.6, 7, TestEntities.blade(kind));
            p.getInventory().setItem(slot++, TestEntities.blade(kind));
        }
        for (var armor : ToukenCraftItems.TOUSOU.values()) p.getInventory().setItem(slot++, new ItemStack(armor.get()));
        p.getInventory().setItem(slot, new ItemStack(ToukenCraftItems.UCHIKO.get()));
        p.setGameMode(GameType.CREATIVE);
    }
}
