package com.github.toukencraft.toukencraft.test.manual;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.test.manual.ScenarioManager.Entry;
import com.github.toukencraft.toukencraft.test.manual.client.ScenarioScreen;
import com.github.toukencraft.toukencraft.test.manual.environment.TestWorld;
import com.mojang.blaze3d.platform.InputConstants;
import com.github.toukencraft.toukencraft.client.gui.ToukenGuiScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.render.state.GuiRenderState;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.lwjgl.glfw.GLFW;

import java.util.UUID;

public final class ManualTests {
    private static final boolean CHECK = Boolean.getBoolean("toukencraft.manualCheck");
    private static final UUID PLAYER = UUID.fromString("23c74750-3fb9-4f30-8097-9d746e8fa211");
    private static boolean started, running, busy;
    private static int previousKey, index, revision;
    private static boolean auto = true, repeat;
    private static int preview, menuTicks;
    private static ScenarioManager manager;
    private static IntegratedServer active;

    public static void select(int number, boolean play) {
        index = Math.floorMod(number, Entry.values().length);
        auto = play;
        revision++;
        preview = 0;
        if (!play) repeat = false;
        Minecraft.getInstance().setScreen(null);
    }

    private static void open(Minecraft game) {
        if (!game.gameDirectory.getAbsoluteFile().toPath().normalize().endsWith("runs/manual")) {
            throw new IllegalStateException("Wrong manual test directory");
        }
        game.options.pauseOnLostFocus = false;
        ToukenCraft.LOGGER.info("Opening manual test world");
        var flows = game.createWorldOpenFlows();
        if (game.getLevelSource().levelExists(TestWorld.NAME)) {
            flows.openWorld(TestWorld.NAME, () -> game.setScreen(new TitleScreen()));
        } else {
            var settings = new LevelSettings(TestWorld.NAME, GameType.CREATIVE,
                    false, Difficulty.NORMAL, true,
                    new GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()),
                    WorldDataConfiguration.DEFAULT);
            flows.createFreshLevel(TestWorld.NAME, settings, new WorldOptions(42L, false, false),
                    WorldPresets::createFlatWorldDimensions, new TitleScreen());
        }
    }

    private static void verifyTooltip(Minecraft game) {
        if (!(game.screen instanceof ToukenGuiScreen screen)) {
            throw new IllegalStateException("Missing inventory screen");
        }
        // Render the first cargo slot into a separate frame without moving the user's cursor.
        var slot = screen.getMenu().getSlot(0);
        int x = (screen.width - 176) / 2 + slot.x + 8;
        int y = (screen.height - 166) / 2 + slot.y + 8;
        var state = new GuiRenderState();
        var graphics = new GuiGraphics(game, state, x, y);
        screen.render(graphics, x, y, 0);
        int[] lines = {0};
        state.forEachText(text -> lines[0]--);
        graphics.renderDeferredElements();
        state.forEachText(text -> lines[0]++);
        if (lines[0] <= 0) throw new IllegalStateException("Missing inventory tooltip");
        ToukenCraft.LOGGER.info("Inventory tooltip rendered: {} lines", lines[0]);
    }

    public static void tick(Minecraft game) {
        if (!started && game.isGameLoadFinished() && game.getOverlay() == null &&
                (game.screen instanceof TitleScreen || game.screen instanceof AccessibilityOnboardingScreen)) {
            started = true;
            open(game);
            return;
        }
        var server = game.getSingleplayerServer();
        if (active != null && active != server) {
            running = false;
            active = null;
            manager = null;
            return;
        }
        if (!started || server == null || game.player == null || game.level == null || server.isPublished()) return;
        if (active == null && game.screen == null && TestWorld.NAME.equals(server.getWorldData().getLevelName())) {
            if (!PLAYER.equals(game.player.getUUID())) throw new IllegalStateException("Unexpected test UUID " + game.player.getUUID());
            active = server;
            manager = new ScenarioManager();
            running = true;
            if (CHECK) game.setScreen(new ScenarioScreen(index, auto));
        }
        if (active != server || !running) return;
        if (CHECK && game.screen instanceof ScenarioScreen) {
            if (++menuTicks < 12) return;
            game.setScreen(null);
        }
        int key = 0;
        for (int k = GLFW.GLFW_KEY_F6; k <= GLFW.GLFW_KEY_F10; k++) {
            if (InputConstants.isKeyDown(game.getWindow(), k)) key = k;
        }
        if (!CHECK && game.screen == null && key != previousKey) {
            switch (key) {
                case GLFW.GLFW_KEY_F6 -> game.setScreen(new ScenarioScreen(index, auto));
                case GLFW.GLFW_KEY_F7 -> select(index, auto);
                case GLFW.GLFW_KEY_F8 -> select(index + 1, auto);
                case GLFW.GLFW_KEY_F9 -> select(index, !auto);
                case GLFW.GLFW_KEY_F10 -> {
                    repeat = !repeat;
                    select(index, true);
                }
            }
        }
        previousKey = key;
        if (busy || game.isPaused()) return;
        busy = true;
        var entry = Entry.values()[index];
        if (auto && entry == Entry.Tooltip && ++preview == 14 && game.screen == null) {
            game.setScreen(new InventoryScreen(game.player));
        }
        int request = revision;
        boolean play = auto;
        boolean loop = repeat;
        var current = manager;
        server.execute(() -> {
            var p = server.getPlayerList().getPlayer(PLAYER);
            boolean done;
            try {
                done = p != null && p.isAlive() && current.update(p, request, entry, play, CHECK, loop);
            } catch (RuntimeException ex) {
                ToukenCraft.LOGGER.error("Manual scenario failed: " + entry, ex);
                game.execute(() -> {
                    busy = false;
                    if (CHECK) game.stop();
                    else game.setScreen(new ScenarioScreen(index, auto));
                });
                return;
            }
            game.execute(() -> {
                busy = false;
                if (!done || request != revision) return;
                if (!CHECK) {
                    if (game.screen == null) select(index, true);
                    return;
                }
                if (entry == Entry.Inventory) {
                    try {
                        verifyTooltip(game);
                    } catch (RuntimeException ex) {
                        running = false;
                        ToukenCraft.LOGGER.error("Inventory tooltip check failed", ex);
                        game.stop();
                        return;
                    }
                }
                if (index + 1 < Entry.values().length) select(index + 1, true);
                else {
                    running = false;
                    ToukenCraft.LOGGER.info("Manual scenario checks passed: {}", Entry.values().length);
                    game.stop();
                }
            });
        });
    }
}
