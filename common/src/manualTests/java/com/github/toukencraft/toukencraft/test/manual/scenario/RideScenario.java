package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import com.github.toukencraft.toukencraft.test.manual.environment.TestPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;

public final class RideScenario implements Scenario {
    @Override
    public void setup(ServerPlayer p) {
        int i = 0;
        for (var kind : ToukenEnum.values()) {
            double x = (i - (ToukenEnum.values().length - 1) / 2.0) * 2.6;
            var boat = TestEntities.spawn(p, EntityTypes.OAK_BOAT, x, 7);
            var cart = TestEntities.spawn(p, EntityTypes.MINECART, x, 11);
            if (!TestEntities.actor(p, kind, x, 7, TestEntities.blade(kind)).startRiding(boat)
                    || !TestEntities.actor(p, kind, x, 11, TestEntities.blade(kind)).startRiding(cart)) {
                throw new IllegalStateException("Cannot ride " + kind);
            }
            i++;
        }
        TestPlayer.move(p, 0, -4, 5);
    }
}
