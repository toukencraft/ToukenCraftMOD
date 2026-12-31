package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class BreakScenario implements Scenario {
    private ToukenEntity mob;
    private ItemStack blade;

    @Override
    public void setup(ServerPlayer p) {
        mob = TestEntities.actor(p, ToukenEnum.TEST, 0, 2, TestEntities.packed(2, false));
        mob.setHealth(1);
        blade = TestEntities.packed(3, false);
        blade.setDamageValue(blade.getMaxDamage() - 1);
        p.setItemInHand(InteractionHand.MAIN_HAND, blade);
    }

    @Override
    public void tick(ServerPlayer p, int t) {
        if (t == 20) mob.hurt(p.damageSources().generic(), 10);
        if (t == 65 && p.getMainHandItem() == blade) {
            blade.hurtAndBreak(1, p, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        }
    }

    @Override
    public void verify(ServerPlayer p) {
        // A returned item may already occupy the selected slot by the time we check.
        if (mob.isAlive() || !blade.isEmpty()) {
            throw new IllegalStateException("Unexpected Break result");
        }
    }
}
