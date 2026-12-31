package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.skeleton.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class CombatScenario implements Scenario {
    private ToukenEntity mob;
    private Skeleton target;

    @Override
    public void setup(ServerPlayer p) {
        mob = TestEntities.dummy(p, -2, 4);
        target = TestEntities.spawn(p, EntityTypes.SKELETON, 2, 7);
        target.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        target.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        target.setNoAi(true);
    }

    @Override
    public void tick(ServerPlayer p, int t) {
        if (t == 20) {
            target.setNoAi(false);
            mob.setNoAi(false);
        }
    }
}
