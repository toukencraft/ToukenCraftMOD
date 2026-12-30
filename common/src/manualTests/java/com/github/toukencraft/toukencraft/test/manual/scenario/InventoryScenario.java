package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

public final class InventoryScenario implements Scenario {
    private ToukenEntity mob;

    @Override
    public void setup(ServerPlayer p) {
        mob = TestEntities.actor(p, ToukenEnum.TEST, 0, 2, TestEntities.packed(15, true));
        int i = 1;
        for (var armor : ToukenCraftItems.TOUSOU.values()) p.getInventory().setItem(i++, new ItemStack(armor.get()));
        p.getInventory().setItem(i, new ItemStack(Items.IRON_CHESTPLATE));
    }

    @Override
    public void tick(ServerPlayer p, int t) {
        if (t != 12 || !mob.mayOpen(p)) return;
        boolean shift = p.isShiftKeyDown();
        p.setShiftKeyDown(true);
        try {
            p.interactOn(mob, InteractionHand.MAIN_HAND, Vec3.ZERO);
        } finally {
            p.setShiftKeyDown(shift);
        }
    }

    @Override
    public void verify(ServerPlayer p) {
        if (!(p.containerMenu instanceof com.github.toukencraft.toukencraft.menu.ToukenGuiMenu)) {
            throw new IllegalStateException("Unexpected Inventory result");
        }
    }
}
