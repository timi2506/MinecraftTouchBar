package com.timi2506.minecrafttouchbar.client.mixin;

import com.timi2506.minecrafttouchbar.client.touchbar.TouchBarManager;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Legacy HUD mixin for Minecraft 26.1 where hotbar/hearts/food/armor rendering still lives on {@link Gui}.
 */
@Mixin(Gui.class)
public class GuiHudLegacy261Mixin {
    @Inject(
            method = "extractItemHotbar(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/DeltaTracker;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void minecrafttouchbar$hideDefaultHotbar(GuiGraphicsExtractor extractor, DeltaTracker deltaTracker, CallbackInfo ci) {
        if (TouchBarManager.shouldHideDefaultHotbar()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "extractHearts(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIIIFIIIZ)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void minecrafttouchbar$hideDefaultHearts(
            GuiGraphicsExtractor extractor, Player player,
            int left, int top, int rowHeight, int regenIndex,
            float maxHealth, int currentHealth, int displayHealth, int absorption,
            boolean blink, CallbackInfo ci
    ) {
        if (TouchBarManager.shouldHideDefaultHearts()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "extractFood(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;II)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void minecrafttouchbar$hideDefaultFood(
            GuiGraphicsExtractor extractor, Player player, int top, int right, CallbackInfo ci
    ) {
        if (TouchBarManager.shouldHideDefaultFood()) {
            ci.cancel();
        }
    }

    @Inject(
            method = "extractArmor(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/world/entity/player/Player;IIII)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private static void minecrafttouchbar$hideDefaultArmor(
            GuiGraphicsExtractor extractor, Player player,
            int top, int heartRows, int height, int left, CallbackInfo ci
    ) {
        if (TouchBarManager.shouldHideDefaultArmor()) {
            ci.cancel();
        }
    }
}
