package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.init.ToukenCraftItems;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class MaintenanceScenario implements Scenario {
    private ToukenEntity mob;

    @Override
    public void setup(ServerPlayer p) {
        mob = TestEntities.dummy(p, 0, 2);
        mob.setHealth(mob.getMaxHealth() - 8);
        p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ToukenCraftItems.UCHIKO.get()));
    }

    @Override
    public void tick(ServerPlayer p, int t) {
        if (t >= 20 && t <= 48 && t % 4 == 0 && mob.isAlive()) {
            p.interactOn(mob, InteractionHand.MAIN_HAND, Vec3.ZERO);
        }
    }

    @Override
    public void verify(ServerPlayer p) {
        if (!(mob.getHealth() == mob.getMaxHealth() && p.getMainHandItem().getDamageValue() == 8)) {
            throw new IllegalStateException("Unexpected Maintenance result");
        }
    }
}
