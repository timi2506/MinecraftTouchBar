package com.timi2506.minecrafttouchbar.client.mixin;

import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public class HudHotbarModernMixin {
    @Inject(
            method = "extractItemHotbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void minecrafttouchbar$hideDefaultHotbar(GuiGraphicsExtractor extractor, CallbackInfo ci) {
        if (TouchBarManager.shouldHideDefaultHotbar()) {
            ci.cancel();
        }
    }
}
