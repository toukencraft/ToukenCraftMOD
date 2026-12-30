package com.github.toukencraft.toukencraft.mixin;

import com.github.toukencraft.toukencraft.test.manual.ManualTests;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class ManualTestMixin {
    @Inject(method = "tick", at = @At("TAIL"))
    private void toukencraft$manualTick(CallbackInfo ci) {
        ManualTests.tick((Minecraft) (Object) this);
    }
}
