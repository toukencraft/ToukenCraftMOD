package com.github.toukencraft.toukencraft.client.gui;

import com.github.toukencraft.toukencraft.ToukenCraft;
import com.github.toukencraft.toukencraft.entity.ToukenEntity;
import com.github.toukencraft.toukencraft.menu.ToukenGuiMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;


public class ToukenGuiScreen extends AbstractContainerScreen<ToukenGuiMenu> {
    private static final Identifier BACKGROUND_LOCATION =
            Identifier.fromNamespaceAndPath(ToukenCraft.MOD_ID, "textures/gui/container/inventory.png");

    private final ToukenEntity entity;

    public ToukenGuiScreen(ToukenGuiMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.entity = menu.toukenEntity;
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        if (entity == null || !entity.isAlive()) onClose();
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor guiGraphics) {
        super.extractBackground(guiGraphics);

        var offsetX = (this.width - this.imageWidth) / 2;
        var offsetY = (this.height - this.imageHeight) / 2;
        guiGraphics.blit(
                GuiPipeline.TEXTURED,
                BACKGROUND_LOCATION,
                offsetX, offsetY,
                0, 0,
                this.imageWidth, this.imageHeight,
                256, 256
        );

        if (entity != null) {
            /* スロットのサイズ(w/h) */
            final int slotSize = 18;
            /* 左端のスロットを開始するx座標 */
            final int xOffset1 = 8;
            /* 刀剣のスロット類を開始するy座標 */
            final int yOffset1 = 18;

            EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
                    guiGraphics,
                    offsetX + xOffset1 + slotSize,
                    offsetY + yOffset1,
                    offsetX + xOffset1 + 3 * slotSize - 2,
                    offsetY + yOffset1 + 3 * slotSize - 2,
                    20,
                    0f,
                    entity
            );
        }
    }
}
