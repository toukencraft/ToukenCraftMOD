package com.github.toukencraft.toukencraft.test;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;

public final class FabricTests implements FabricGameTest {
    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void migration(GameTestHelper helper) { MigrationTest.run(helper); }

    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void reconnect(GameTestHelper helper) { ReconnectTest.run(helper); }

    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void recipes(GameTestHelper helper) { GameplayTests.recipes(helper); }

    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void anvil(GameTestHelper helper) { GameplayTests.anvil(helper); }

    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void armor(GameTestHelper helper) { GameplayTests.armor(helper); }

    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void follow(GameTestHelper helper) { GameplayTests.follow(helper); }

    @GameTest(template = "toukencraft:empty", timeoutTicks = 80)
    public void targets(GameTestHelper helper) { GameplayTests.targets(helper); }
}
