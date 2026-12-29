package com.github.toukencraft.toukencraft.mixin;

import com.github.toukencraft.toukencraft.ToukenCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ClientSmokeMixin {
    @Inject(method = "onGameLoadFinished", at = @At("RETURN"))
    private void toukencraft$finish(CallbackInfo ci) {
        Minecraft game = (Minecraft) (Object) this;
        if (MenuScreens.selfTest()) throw new IllegalStateException("Unregistered menu screens");
        var texture = ToukenCraft.id("textures/gui/container/inventory.png");
        if (game.getResourceManager().getResource(texture).isEmpty()) throw new IllegalStateException("Missing menu texture");
        ToukenCraft.LOGGER.info("ToukenCraft client startup checks passed");
        game.stop();
    }
}
