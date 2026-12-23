package com.timi2506.minecrafttouchbar.client.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.timi2506.minecrafttouchbar.client.touchbar.VirtualKeyManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InputConstants.class)
public class InputConstantsModernMixin {
    @Inject(method = "isKeyDown(I)Z", at = @At("HEAD"), cancellable = true)
    private static void minecrafttouchbar$isKeyDown(int key, CallbackInfoReturnable<Boolean> cir) {
        if (VirtualKeyManager.isKeyHeld(key)) {
            cir.setReturnValue(true);
        }
    }
}
