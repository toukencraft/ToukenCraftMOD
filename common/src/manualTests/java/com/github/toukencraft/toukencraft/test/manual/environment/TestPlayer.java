package com.github.toukencraft.toukencraft.test.manual.environment;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import java.util.Set;

public final class TestPlayer {
    public static void reset(ServerPlayer p) {
        p.stopRiding();
        if (p.containerMenu != p.inventoryMenu) p.closeContainer();
        p.setGameMode(GameType.SURVIVAL);
        p.getInventory().clearContent();
        p.getInventory().setSelectedSlot(0);
        p.removeAllEffects();
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        p.getFoodData().setFoodLevel(20);
        move(p, 0, 0, 12);
    }

    public static void move(ServerPlayer p, double x, double z, float pitch) {
        p.teleportTo(p.level(), x + .5, TestWorld.feetY(p.level()), z + .5, Set.of(), 0, pitch, false);
    }
}
