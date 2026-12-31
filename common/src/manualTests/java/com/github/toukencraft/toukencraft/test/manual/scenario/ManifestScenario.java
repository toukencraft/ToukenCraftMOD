package com.github.toukencraft.toukencraft.test.manual.scenario;

import com.github.toukencraft.toukencraft.data.ToukenEnum;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.test.manual.Scenario;
import com.github.toukencraft.toukencraft.test.manual.environment.TestEntities;
import com.github.toukencraft.toukencraft.test.manual.environment.TestPlayer;
import com.github.toukencraft.toukencraft.test.manual.environment.TestWorld;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class ManifestScenario implements Scenario {
    private final boolean blocked;
    private ToukenEntity actor;

    public ManifestScenario(boolean blocked) { this.blocked = blocked; }

    @Override
    public void setup(ServerPlayer p) {
        p.setItemInHand(InteractionHand.MAIN_HAND, TestEntities.blade(ToukenEnum.KASHUU_KIYOMITSU));
        p.setItemInHand(InteractionHand.OFF_HAND, TestEntities.blade(ToukenEnum.KASEN_KANESADA));
        var floor = TestWorld.floor(p.level(), 0, 2);
        p.level().setBlockAndUpdate(floor, Blocks.GOLD_BLOCK.defaultBlockState());
        if (blocked) p.level().setBlockAndUpdate(floor.above(2), Blocks.GLASS.defaultBlockState());
        TestPlayer.move(p, 0, 0, blocked ? 39 : 24);
    }

    @Override
    public void tick(ServerPlayer p, int t) {
        if (t == 20) {
            var pos = TestWorld.floor(p.level(), 0, 2);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos).add(0, .5, 0), Direction.UP, pos, false);
            p.gameMode.useItemOn(p, p.level(), p.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            var found = p.level().getEntitiesOfClass(ToukenEntity.class, new AABB(pos.above()).inflate(.5));
            if (blocked) {
                if (!found.isEmpty() || p.getMainHandItem().isEmpty()) throw new IllegalStateException("Blocked summon");
            } else {
                actor = found.getFirst();
                actor.setNoAi(true);
            }
        }
        if (t == 56 && actor != null && actor.isAlive()) p.interactOn(actor, InteractionHand.MAIN_HAND, Vec3.ZERO);
    }

    @Override
    public void verify(ServerPlayer p) {
        if (!(!p.getMainHandItem().isEmpty() && !p.getOffhandItem().isEmpty() && (blocked || actor.isRemoved()))) {
            throw new IllegalStateException("Unexpected Manifest result");
        }
    }
}
