package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public final class TooltipScenario implements Scenario {
    private static List<Component> contents(ItemStack stack, Item.TooltipContext context) {
        List<Component> lines = new ArrayList<>();
        stack.getItem().appendHoverText(stack, context, lines, TooltipFlag.NORMAL);
        return lines;
    }

    @Override
    public void verify(ServerPlayer player) {
        var context = Item.TooltipContext.of(player.serverLevel());
        var inventory = player.getInventory();
        int[] expectedLines = {0, 1, 5, 6, 6, 6};
        for (int i = 0; i < expectedLines.length; i++) {
            var blade = contents(inventory.getItem(i), context);
            // Five stored stacks plus armor should match six occupied slots.
            var box = contents(inventory.getItem(27 + (i == 5 ? 3 : i)), context);
            if (blade.size() != expectedLines[i] || !blade.equals(box)) {
                throw new IllegalStateException("Unexpected blade tooltip in hotbar slot " + (i + 1) + ": " + blade);
            }
        }
    }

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
