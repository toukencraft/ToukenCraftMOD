package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import com.github.toukencraft.toukencraft.test.manual.environment.TestPlayer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.level.block.Blocks;

public final class FollowScenario implements Scenario {
    private final boolean restricted;

    public FollowScenario(boolean restricted) { this.restricted = restricted; }

    @Override
    public void setup(ServerPlayer p) {
        for (int i = 0; i < (restricted ? 2 : 1); i++) {
            int z = 3 + i * 3;
            var wolf = TestEntities.spawn(p, EntityType.WOLF, -2, z);
            wolf.tame(p);
            wolf.setOrderedToSit(false);
            var mob = TestEntities.dummy(p, 2, z);
            mob.setNoAi(false);
            if (!restricted) continue;
            if (i == 0) {
                wolf.startRiding(TestEntities.spawn(p, EntityType.BOAT, -2, z));
                mob.startRiding(TestEntities.spawn(p, EntityType.BOAT, 2, z));
            } else {
                for (var pet : new TamableAnimal[]{wolf, mob}) {
                    var post = pet.blockPosition().south();
                    p.serverLevel().setBlockAndUpdate(post, Blocks.OAK_FENCE.defaultBlockState());
                    pet.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(p.serverLevel(), post), true);
                }
            }
        }
    }

    @Override
    public void tick(ServerPlayer p, int t) {
        if (t == 20) TestPlayer.move(p, 0, -7, 8);
        if (t == 70) TestPlayer.move(p, 0, -18, 8);
    }
}
