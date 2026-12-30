package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class TooltipScenario implements Scenario {
    @Override
    public void setup(ServerPlayer p) {
        int slot = 0;
        for (int n : new int[]{0, 1, 5, 6, 15}) {
            p.getInventory().setItem(slot, TestEntities.packed(n, false));
            var box = new ItemStack(Items.SHULKER_BOX);
            var contents = p.getInventory().getItem(slot).get(DataComponents.CONTAINER);
            if (contents != null) box.set(DataComponents.CONTAINER, contents);
            p.getInventory().setItem(27 + slot++, box);
        }
        p.getInventory().setItem(5, TestEntities.packed(5, true));
    }
}
