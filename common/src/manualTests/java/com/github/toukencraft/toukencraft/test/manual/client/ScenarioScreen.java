package com.github.toukencraft.toukencraft.test.manual.client;

import com.github.toukencraft.toukencraft.test.manual.ManualTests;
import com.github.toukencraft.toukencraft.test.manual.ScenarioManager.Entry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ScenarioScreen extends Screen {
    private final int current;
    private final boolean auto;

    public ScenarioScreen(int current, boolean auto) {
        super(Component.translatable("toukencraft_test.menu"));
        this.current = current;
        this.auto = auto;
    }

    @Override
    protected void init() {
        int left = width / 2 - 150;
        int top = height / 2 - 76;
        for (var entry : Entry.values()) {
            int i = entry.ordinal();
            var label = Component.literal((i == current ? "> " : "") + (i + 1) + "  ").append(entry.title());
            addRenderableWidget(Button.builder(label, b -> ManualTests.select(i, auto))
                    .bounds(left + i % 2 * 152, top + i / 2 * 22, 148, 20).build());
        }
        addRenderableWidget(Button.builder(Component.translatable("toukencraft_test.auto").append(auto ? " ON" : " OFF"),
                b -> ManualTests.select(current, !auto)).bounds(left + 152, top + 110, 148, 20).build());
        String[] keys = {"prev", "reset", "next"};
        for (int i = 0; i < keys.length; i++) {
            int offset = i - 1;
            addRenderableWidget(Button.builder(Component.translatable("toukencraft_test." + keys[i]),
                    b -> ManualTests.select(current + offset, auto)).bounds(left + i * 101, top + 140, 98, 20).build());
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int x, int y, float partial) {
        super.extractRenderState(graphics, x, y, partial);
        graphics.centeredText(font, title, width / 2, height / 2 - 94, 0xffffffff);
    }
}
