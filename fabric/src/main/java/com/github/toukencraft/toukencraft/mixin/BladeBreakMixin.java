package com.github.toukencraft.toukencraft.mixin;

import com.github.toukencraft.toukencraft.item.BladeContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

@Mixin(ItemStack.class)
abstract class BladeBreakMixin {
    // Vanilla has resolved durability and enchantments. The stack still owns its contents.
    @Inject(method = "hurtAndBreak(ILnet/minecraft/server/level/ServerLevel;Lnet/minecraft/server/level/ServerPlayer;Ljava/util/function/Consumer;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;shrink(I)V"))
    private void toukencraft$returnCargo(int damage, net.minecraft.server.level.ServerLevel level, ServerPlayer user, Consumer<Item> onBreak, CallbackInfo ci) {
        BladeContents.onBreak((ItemStack) (Object) this, user);
    }
}
