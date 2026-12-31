package com.github.toukencraft.toukencraft.test;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("toukencraft")
@PrefixGameTestTemplate(false)
public final class NeoForgeTests {
    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void migration(GameTestHelper helper) { MigrationTest.run(helper); }

    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void reconnect(GameTestHelper helper) { ReconnectTest.run(helper); }

    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void recipes(GameTestHelper helper) { GameplayTests.recipes(helper); }

    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void anvil(GameTestHelper helper) { GameplayTests.anvil(helper); }

    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void armor(GameTestHelper helper) { GameplayTests.armor(helper); }

    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void follow(GameTestHelper helper) { GameplayTests.follow(helper); }

    @GameTest(template = "empty", templateNamespace = "toukencraft", timeoutTicks = 80)
    public static void targets(GameTestHelper helper) { GameplayTests.targets(helper); }
}
