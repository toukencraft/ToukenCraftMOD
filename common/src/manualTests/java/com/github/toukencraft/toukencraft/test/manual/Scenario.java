package com.github.toukencraft.toukencraft.test.manual;

import net.minecraft.server.level.ServerPlayer;

public interface Scenario {
    void setup(ServerPlayer player);
    default void verify(ServerPlayer player) {}
    default void tick(ServerPlayer player, int elapsed) {}
}
