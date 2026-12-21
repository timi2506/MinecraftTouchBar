package com.timi2506.minecrafttouchbar.client.mixin;

import com.timi2506.minecrafttouchbar.client.liveactivity.plugins.AdvancementLiveActivityPlugin;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.client.gui.components.toasts.AdvancementToast;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AdvancementToast.class)
public class AdvancementToastMixin {
    @Inject(method = "<init>(Lnet/minecraft/advancements/AdvancementHolder;)V", at = @At("RETURN"))
    private void minecrafttouchbar$onAdvancementToastCreated(AdvancementHolder advancement, CallbackInfo ci) {
        AdvancementLiveActivityPlugin.onAdvancementUnlocked(advancement);
    }
}
